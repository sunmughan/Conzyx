package com.codeair.mhe.mcp

import com.codeair.mhe.runtime.RuntimeInstaller
import org.json.JSONObject
import java.io.BufferedWriter
import java.io.File
import java.io.OutputStreamWriter
import java.io.RandomAccessFile
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.BlockingQueue
import java.util.concurrent.TimeUnit

/** Lifecycle states of an MCP server session. */
enum class McpSessionState {
    IDLE, STARTING, INITIALIZING, RUNNING, STOPPING, STOPPED, FAILED
}

/**
 * A spawned MCP server process behind a test seam. Implementations speak
 * newline-delimited JSON-RPC on stdin/stdout (the MCP stdio transport).
 */
interface McpManagedProcess {
    /** Writes one JSON-RPC message line to the server's stdin. */
    fun writeLine(line: String)

    /** Reads one stdout line, or null on timeout / EOF. */
    fun readLine(timeoutMs: Long): String?

    /** Drains stderr lines captured so far (diagnostics ring buffer). */
    fun drainStderr(): List<String>

    fun isAlive(): Boolean

    /** SIGTERM-equivalent; waits up to [graceMs], returns true if the process exited. */
    fun destroyGracefully(graceMs: Long): Boolean

    fun destroyForcibly()
    fun exitCode(): Int?
}

/** Creates [McpManagedProcess] instances. The real factory uses ProcessBuilder. */
interface McpProcessFactory {
    fun start(command: String, args: List<String>, env: Map<String, String>, workingDir: File?): McpManagedProcess
}

private const val STDERR_RING_CAPACITY = 200

/**
 * One shell word, single-quoted only when it contains a character outside
 * the safe set (Python shlex.quote behaviour). The server [command] itself
 * is a shell fragment by design (catalog templates store "npx -y <package>"),
 * so it is passed through verbatim; only the separate [args] tokens are quoted.
 */
internal fun shellQuote(value: String): String {
    if (value.isEmpty()) return "''"
    if (value.all { it.isLetterOrDigit() || it in "@%+=:,./-" }) return value
    return "'" + value.replace("'", "'\\''") + "'"
}

/** Builds the `bash -lc` string for one stdio server: command fragment plus quoted args. */
internal fun guestShellCommand(command: String, args: List<String>): String =
    (listOf(command) + args.map(::shellQuote)).joinToString(" ").trim()

/** Spawns one long-lived guest command. Test seam for [GuestMcpProcessFactory]. */
interface GuestProcessSpawner {
    fun spawn(
        guestCommand: List<String>,
        env: Map<String, String>,
        workingDir: File?,
        outputFile: File,
    ): Process
}

/**
 * Production [GuestProcessSpawner]: runs the command through
 * [RuntimeInstaller.process] (proot + rootfs), the same guest spawn path
 * the agent bridges use. MetaAutomationRunner's execGuest is one-shot only
 * and cannot host a long-lived stdio server, so this calls process()
 * directly and keeps the returned process alive.
 */
class RuntimeInstallerGuestSpawner(
    private val installer: RuntimeInstaller,
) : GuestProcessSpawner {
    override fun spawn(
        guestCommand: List<String>,
        env: Map<String, String>,
        workingDir: File?,
        outputFile: File,
    ): Process {
        val installed = installer.installedRuntimeOrNull()
            ?: throw IllegalStateException(
                "Core runtime is not installed. Reopen Conzyx to repair it before starting an MCP server."
            )
        // A configured host working dir is bound to /workspace; otherwise the
        // guest root home is the cwd, exactly as execGuest does.
        val workspace = workingDir?.takeIf { it.isDirectory } ?: File(installed.rootfs, "root")
        return installer.process(
            installed.proot,
            installed.rootfs,
            workspace,
            env,
            guestCommand,
            guestWorkspacePath = "/workspace",
            emulateHardLinks = false,
            outputFile = outputFile,
        )
    }
}

/**
 * Production [McpManagedProcess] backed by a guest [Process] from
 * [RuntimeInstaller.process].
 *
 * The native launcher merges stdout AND stderr into one capture file
 * ([outputFile]; NativeSpawnProcess.getErrorStream is always empty, and
 * the DSH bridge documents the same merge), so a blocking
 * BufferedReader over process.inputStream would see EOF on the empty file
 * and exit before the server ever answers. This reader polls the capture
 * file the way every agent bridge does (offset + RandomAccessFile) and
 * splits merged lines: lines starting with "{" are JSON-RPC on stdout,
 * everything else is a diagnostic kept in the stderr ring. A JSON-looking
 * stderr line misclassified as stdout is harmless: the session skips
 * frames whose id does not match the pending request.
 */
class GuestMcpManagedProcess(
    private val process: Process,
    private val outputFile: File,
) : McpManagedProcess {
    private val stdin: BufferedWriter = BufferedWriter(OutputStreamWriter(process.outputStream, Charsets.UTF_8))
    private val stdoutQueue: BlockingQueue<String> = ArrayBlockingQueue(1024)
    private val stderrRing: BlockingQueue<String> = ArrayBlockingQueue(STDERR_RING_CAPACITY)
    @Volatile private var closed = false

    init {
        // The native launcher creates the capture file on spawn, but the
        // reader may start first; make sure the file exists so the poll
        // loop never dies on a FileNotFoundException before output arrives.
        runCatching {
            outputFile.parentFile?.mkdirs()
            if (!outputFile.exists()) outputFile.createNewFile()
        }
        Thread({
            runCatching {
                RandomAccessFile(outputFile, "r").use { file ->
                    var offset = 0L
                    val pending = StringBuilder()
                    while (!closed) {
                        val length = outputFile.length()
                        if (length < offset) offset = 0L // capture file was replaced; re-read from the start
                        if (length > offset) {
                            file.seek(offset)
                            val bytes = ByteArray(minOf(length - offset, 16L * 1024).toInt())
                            val count = file.read(bytes)
                            if (count > 0) {
                                offset += count
                                pending.append(bytes.decodeToString(0, count))
                                var newline = pending.indexOf("\n")
                                while (newline >= 0) {
                                    val line = pending.substring(0, newline).trimEnd('\r')
                                    pending.delete(0, newline + 1)
                                    if (line.isNotBlank()) {
                                        if (line.trimStart().startsWith("{")) {
                                            stdoutQueue.offer(line)
                                        } else if (!stderrRing.offer(line)) {
                                            stderrRing.poll()
                                            stderrRing.offer(line)
                                        }
                                    }
                                    newline = pending.indexOf("\n")
                                }
                            }
                            continue
                        }
                        if (!process.isAlive) break // drained and dead: nothing more will arrive
                        Thread.sleep(20)
                    }
                }
            }
        }, "mcp-guest-stdout-reader").apply { isDaemon = true }.start()
    }

    @Synchronized
    override fun writeLine(line: String) {
        stdin.write(line)
        stdin.newLine()
        stdin.flush()
    }

    override fun readLine(timeoutMs: Long): String? =
        stdoutQueue.poll(timeoutMs, TimeUnit.MILLISECONDS)

    override fun drainStderr(): List<String> {
        val out = mutableListOf<String>()
        stderrRing.drainTo(out)
        return out
    }

    /** Last stderr lines captured from the server process (diagnostics). */
    fun diagnostics(): List<String> = drainStderr()

    override fun isAlive(): Boolean = process.isAlive

    override fun destroyGracefully(graceMs: Long): Boolean {
        closed = true
        process.destroy()
        val exited = runCatching {
            process.waitFor(graceMs, TimeUnit.MILLISECONDS)
        }.getOrDefault(false)
        runCatching { outputFile.delete() }
        return exited
    }

    override fun destroyForcibly() {
        closed = true
        process.destroyForcibly()
        runCatching { outputFile.delete() }
    }

    override fun exitCode(): Int? = if (process.isAlive) null else process.exitValue()
}

/**
 * Production [McpProcessFactory] spawning stdio servers inside the guest
 * runtime (proot + node), never on the Android host.
 *
 * The old host ProcessBuilder looked for one executable literally named
 * "npx -y @modelcontextprotocol/server-sqlite" and npx is not on the host
 * PATH, so every catalog server failed at start. Splitting the command
 * alone would not fix it either: node/npx live only inside the guest
 * rootfs (/usr/local/bin, on the guest PATH set by RuntimeInstaller).
 * This factory therefore runs `bash -lc "<command> <quoted args>"` in
 * the guest, exactly like RuntimeInstaller.execGuest does, and passes the
 * server env through the proot environment (never through the shell).
 */
class GuestMcpProcessFactory(
    private val spawner: GuestProcessSpawner,
    private val cacheDir: File,
) : McpProcessFactory {
    override fun start(
        command: String,
        args: List<String>,
        env: Map<String, String>,
        workingDir: File?,
    ): McpManagedProcess {
        val outputFile = File(cacheDir, "mcp-server-${System.nanoTime()}.log").apply {
            parentFile?.mkdirs()
            createNewFile()
        }
        val guestCommand = listOf("/usr/bin/env", "bash", "-lc", guestShellCommand(command, args))
        val process = spawner.spawn(guestCommand, env, workingDir, outputFile)
        return GuestMcpManagedProcess(process, outputFile)
    }
}

/**
 * Hardened lifecycle for one stdio MCP server: spawn, initialize handshake,
 * health pings, bounded restarts with backoff, and graceful shutdown.
 *
 * All blocking I/O honors [ioTimeoutMs], except the initialize handshake,
 * which honors [handshakeTimeoutMs]: a cold `npx -y` first run downloads
 * the server package before it answers, which takes far longer than 15s.
 * A server that never answers still fails honestly instead of hanging.
 */
class McpServerSession(
    val server: McpServerInfo,
    // No default: the only production factory is GuestMcpProcessFactory
    // (guest runtime); a host ProcessBuilder default silently reintroduced
    // the unsplit-command / no-npx start failure. Callers must pass a
    // factory explicitly — MainViewModel wires the guest one.
    private val processFactory: McpProcessFactory,
    // RPC timeout for every call after the handshake.
    private val ioTimeoutMs: Long = 15_000,
    // Handshake timeout, separate from ioTimeoutMs: the first run of a
    // seeded `npx -y` server downloads its package before answering, so
    // the handshake gets 120s instead of being killed at 15s.
    private val handshakeTimeoutMs: Long = 120_000,
    private val maxRestarts: Int = 3,
    private val restartBackoffMs: Long = 2_000,
    private val clock: () -> Long = System::currentTimeMillis
) {
    @Volatile
    var state: McpSessionState = McpSessionState.IDLE
        private set

    private var process: McpManagedProcess? = null
    private var restartsUsed = 0
    private val lock = Any()

    /** Number of restarts consumed so far (0 on a fresh session). */
    fun restartsUsed(): Int = restartsUsed

    /**
     * Starts the server process and performs the MCP initialize handshake.
     * Returns true when the session reaches RUNNING.
     */
    fun start(resolvedEnv: Map<String, String>): Boolean {
        synchronized(lock) {
            if (state == McpSessionState.RUNNING || state == McpSessionState.INITIALIZING) return true
            state = McpSessionState.STARTING
            return try {
                process = processFactory.start(
                    server.command,
                    server.args,
                    resolvedEnv,
                    server.workingDir?.let { File(it) }
                )
                state = McpSessionState.INITIALIZING
                if (performHandshake()) {
                    state = McpSessionState.RUNNING
                    true
                } else {
                    fail("initialize handshake failed")
                    false
                }
            } catch (t: Throwable) {
                fail("process start failed: ${t.message}")
                false
            }
        }
    }

    /**
     * Ensures the session is RUNNING, restarting a dead process within the
     * bounded restart budget. Returns true when RUNNING afterwards.
     */
    fun ensureRunning(resolvedEnv: Map<String, String>): Boolean {
        synchronized(lock) {
            val proc = process
            if (state == McpSessionState.RUNNING && proc != null && proc.isAlive()) return true
            if (restartsUsed >= maxRestarts) {
                fail("restart budget exhausted ($restartsUsed/$maxRestarts)")
                return false
            }
            restartsUsed++
            if (restartBackoffMs > 0) {
                try {
                    Thread.sleep(restartBackoffMs)
                } catch (ie: InterruptedException) {
                    Thread.currentThread().interrupt()
                    fail("restart interrupted")
                    return false
                }
            }
            killProcess()
            state = McpSessionState.IDLE
            return start(resolvedEnv)
        }
    }

    /** Sends tools/list and returns the advertised tools. */
    fun listTools(): List<McpToolDefinition> {
        val result = rpc(McpProtocol.toolsListRequest()) { McpProtocol.parseToolsList(it) }
        return result
    }

    /** Invokes one tool and returns its text outcome. */
    fun callTool(toolName: String, arguments: JSONObject): McpToolCallOutcome {
        return rpc(McpProtocol.toolsCallRequest(toolName, arguments)) {
            McpProtocol.parseToolsCallResult(it)
        }
    }

    /** Health check: a ping round-trip within the I/O timeout. */
    fun ping(): Boolean {
        return try {
            rpc(McpProtocol.pingRequest()) { true }
        } catch (t: Exception) {
            false
        }
    }

    /** Graceful shutdown: SIGTERM-equivalent, then forcible kill after the grace period. */
    fun stop(graceMs: Long = 3_000) {
        synchronized(lock) {
            if (state == McpSessionState.STOPPED || state == McpSessionState.IDLE) return
            state = McpSessionState.STOPPING
            val proc = process
            process = null
            if (proc != null) {
                val exited = runCatching { proc.destroyGracefully(graceMs) }.getOrDefault(false)
                if (!exited) proc.destroyForcibly()
            }
            state = McpSessionState.STOPPED
        }
    }

    /** Last stderr lines captured from the server process (diagnostics). */
    fun diagnostics(): List<String> = process?.drainStderr() ?: emptyList()

    private fun <T> rpc(req: JSONObject, parse: (JSONObject) -> T): T {
        val proc = synchronized(lock) {
            val p = process
            if (state != McpSessionState.RUNNING || p == null || !p.isAlive()) {
                throw McpTransportException("MCP server '${server.id}' is not running (state=$state)")
            }
            p
        }
        val requestId = req.opt("id")
        val deadline = clock() + ioTimeoutMs
        proc.writeLine(req.toString())
        while (true) {
            val remaining = deadline - clock()
            if (remaining <= 0) throw McpTransportException("MCP server '${server.id}' timed out waiting for a response")
            val line = proc.readLine(remaining) ?: throw McpTransportException(
                "MCP server '${server.id}' closed the connection or timed out"
            )
            if (line.isBlank()) continue
            // The guest launcher merges stderr into the same capture file
            // as stdout, so a non-JSON diagnostic line (proot/node noise)
            // between request and response is skipped, never fatal — the
            // handshake already treats such lines the same way.
            val json = runCatching { JSONObject(line) }.getOrElse { continue }
            // Skip notifications / responses for other ids (e.g. server-initiated pings).
            if (!json.isNull("id") && requestId != null && json.opt("id").toString() != requestId.toString()) {
                continue
            }
            if (json.isNull("id")) continue
            return when (val parsed = McpProtocol.parseResponse(json)) {
                is McpRpcResult.Success -> parse(parsed.result)
                is McpRpcResult.Failure -> throw McpRpcException(parsed.code, parsed.message)
            }
        }
    }

    private fun performHandshake(): Boolean {
        val proc = process ?: return false
        val req = McpProtocol.initializeRequest("mobile-harness", "3.0")
        // Handshake gets its own, longer timeout: a cold `npx -y` first
        // run is still downloading the server package when the 15s RPC
        // timeout would otherwise kill the attempt.
        val deadline = clock() + handshakeTimeoutMs
        proc.writeLine(req.toString())
        while (true) {
            val remaining = deadline - clock()
            if (remaining <= 0) return false
            val line = proc.readLine(remaining) ?: return false
            if (line.isBlank()) continue
            val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
            if (json.isNull("id")) continue // notification; keep waiting
            if (json.opt("id").toString() != req.opt("id").toString()) continue
            val parsed = runCatching { McpProtocol.parseResponse(json) }.getOrNull() ?: return false
            if (parsed is McpRpcResult.Failure) return false
            // Handshake accepted; acknowledge per the MCP lifecycle.
            proc.writeLine(McpProtocol.initializedNotification().toString())
            return true
        }
    }

    private fun fail(reason: String) {
        killProcess()
        state = McpSessionState.FAILED
    }

    private fun killProcess() {
        val proc = process
        process = null
        if (proc != null) {
            runCatching { proc.destroyForcibly() }
        }
    }
}
