package com.codeair.mhe.mcp

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Item 16: stdio MCP servers spawn through the guest runtime (proot +
 * node), never via a host ProcessBuilder. The fake spawner below stands
 * in for RuntimeInstallerGuestSpawner (which needs an Android Context);
 * it captures the exact argv the factory builds.
 */
class GuestMcpProcessFactoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    /** Minimal Process whose stdin the test reads and whose output file the test writes. */
    private class FakeGuestProcess(val outputFile: File) : Process() {
        val stdinBytes = ByteArrayOutputStream()
        @Volatile var alive = true
        var destroyCalls = 0

        override fun getOutputStream(): OutputStream = stdinBytes
        override fun getInputStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun getErrorStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun waitFor(): Int = 0
        override fun waitFor(timeout: Long, unit: TimeUnit): Boolean = !alive
        override fun exitValue(): Int {
            if (alive) throw IllegalThreadStateException("still running")
            return 0
        }

        override fun destroy() {
            destroyCalls++
            alive = false
        }

        override fun destroyForcibly(): Process {
            destroyCalls++
            alive = false
            return this
        }

        override fun isAlive(): Boolean = alive
    }

    private class CapturingSpawner(val process: FakeGuestProcess) : GuestProcessSpawner {
        var guestCommand: List<String>? = null
        var env: Map<String, String>? = null
        var workingDir: File? = null
        @Volatile var outputFile: File? = null
        override fun spawn(
            guestCommand: List<String>,
            env: Map<String, String>,
            workingDir: File?,
            outputFile: File,
        ): Process {
            this.guestCommand = guestCommand
            this.env = env
            this.workingDir = workingDir
            this.outputFile = outputFile
            return process
        }
    }

    @Test
    fun `catalog command goes through guest bash, not a single host executable`() {
        val dir = tempFolder.newFolder("mcp-guest")
        val outputFile = File(dir, "out.log").apply { createNewFile() }
        val process = FakeGuestProcess(outputFile)
        val spawner = CapturingSpawner(process)
        val factory = GuestMcpProcessFactory(spawner, dir)
        val workdir = tempFolder.newFolder("work")

        factory.start(
            "npx -y @modelcontextprotocol/server-sqlite",
            listOf("--db", "workspace.db"),
            mapOf("API_KEY" to "sekret"),
            workdir,
        )

        // The whole command is ONE bash -lc string inside the guest argv:
        // no host executable is ever named "npx -y ...".
        assertEquals(
            listOf(
                "/usr/bin/env",
                "bash",
                "-lc",
                "npx -y @modelcontextprotocol/server-sqlite --db workspace.db",
            ),
            spawner.guestCommand,
        )
        assertEquals(mapOf("API_KEY" to "sekret"), spawner.env)
        assertEquals(workdir, spawner.workingDir)
        assertEquals(spawner.outputFile, File(dir, spawner.outputFile!!.name))
        assertTrue(spawner.outputFile!!.name.startsWith("mcp-server-"))
    }

    @Test
    fun `args with spaces and quotes are shell-quoted, command fragment stays verbatim`() {
        assertEquals(
            "npx -y @modelcontextprotocol/server-sqlite --db 'my db.db'",
            guestShellCommand(
                "npx -y @modelcontextprotocol/server-sqlite",
                listOf("--db", "my db.db"),
            ),
        )
        assertEquals("node server.js --name 'it'\\''s'", guestShellCommand("node server.js", listOf("--name", "it's")))
    }

    @Test
    fun `guest reader delivers json lines and keeps merged stderr as diagnostics`() {
        val dir = tempFolder.newFolder("mcp-guest-reader")
        val outputFile = File(dir, "out.log").apply { createNewFile() }
        val process = FakeGuestProcess(outputFile)
        val managed = GuestMcpManagedProcess(process, outputFile)

        outputFile.appendText("npm warn deprecated package\n")
        outputFile.appendText("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}\n")
        val line = managed.readLine(5_000)
        assertEquals("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}", line)
        assertEquals(listOf("npm warn deprecated package"), managed.diagnostics())

        managed.writeLine("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"ping\"}")
        assertTrue(process.stdinBytes.toString(Charsets.UTF_8).contains("\"method\":\"ping\""))

        assertTrue(managed.destroyGracefully(1_000))
        assertEquals(1, process.destroyCalls)
    }

    @Test
    fun `session handshakes and lists tools through the guest factory, skipping stderr noise`() {
        val dir = tempFolder.newFolder("mcp-guest-session")
        val outputFile = File(dir, "out.log").apply { createNewFile() }
        val process = FakeGuestProcess(outputFile)
        val spawner = CapturingSpawner(process)
        val factory = GuestMcpProcessFactory(spawner, dir)
        // The responder plays the MCP server: it reads what the session
        // wrote to stdin and appends a stderr diagnostic plus the JSON
        // response to the merged capture file, as the guest launcher does.
        val responders = mcpHandshakeResponders()
        // The responder consumes stdin as a byte stream, like the
        // production guest reader: it tracks consumed bytes and only
        // handles complete lines. Counting lines by index loses the
        // first request, because an empty buffer splits to [""] so the
        // first poll consumes index 0 as blank and the real request
        // later lands at that same index and is skipped forever.
        var handledBytes = 0
        val pending = StringBuilder()
        val responder = Thread({
            while (process.alive) {
                val snapshot = process.stdinBytes.toByteArray()
                if (snapshot.size > handledBytes) {
                    pending.append(
                        snapshot.copyOfRange(handledBytes, snapshot.size).toString(Charsets.UTF_8),
                    )
                    var newline = pending.indexOf("\n")
                    while (newline >= 0) {
                        val raw = pending.substring(0, newline + 1)
                        pending.delete(0, newline + 1)
                        handledBytes += raw.toByteArray(Charsets.UTF_8).size
                        val written = raw.trimEnd('\r', '\n')
                        if (written.isNotBlank()) {
                            val req = runCatching { JSONObject(written) }.getOrNull()
                            if (req != null && !req.isNull("id")) {
                                responders[req.optString("method")]?.invoke(req)?.let { reply ->
                                    // The managed process polls the factory's own capture
                                    // file (mcp-server-<nano>.log), not this test's out.log.
                                    val target = spawner.outputFile ?: outputFile
                                    synchronized(target) {
                                        target.appendText("proot: diagnostic noise\n")
                                        target.appendText(reply + "\n")
                                    }
                                }
                            }
                        }
                        newline = pending.indexOf("\n")
                    }
                }
                Thread.sleep(10)
            }
        }, "fake-guest-mcp-server").apply { isDaemon = true; start() }

        try {
            val server = testStdioServer("sqlite").copy(
                command = "npx -y @modelcontextprotocol/server-sqlite",
                args = listOf("--db", "workspace.db"),
            )
            val session = McpServerSession(server, factory, ioTimeoutMs = 5_000, restartBackoffMs = 0)
            assertTrue(session.start(mapOf("K" to "V")))
            assertEquals(McpSessionState.RUNNING, session.state)
            val tools = session.listTools()
            assertEquals(listOf("echo"), tools.map { it.name })
            // The guest argv carried the full command as one bash string.
            assertEquals(
                "npx -y @modelcontextprotocol/server-sqlite --db workspace.db",
                spawner.guestCommand!!.last(),
            )
            assertEquals("V", spawner.env!!["K"])
            assertTrue(session.diagnostics().any { it.contains("proot: diagnostic noise") })
            session.stop()
            assertEquals(McpSessionState.STOPPED, session.state)
        } finally {
            process.destroyForcibly()
            responder.join(2_000)
        }
    }
}
