package com.codeair.mhe.runtime

import com.codeair.mhe.browser.bridgePortForProject
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Meta Automation guest runner: clones sunmughan/meta-automation into the
 * guest, runs its non-interactive setup from the dialog answers, and starts
 * / stops / polls the detached node workers through one-shot guest commands.
 *
 * File writes (answers JSON, .env upserts) happen from Kotlin straight into
 * the guest rootfs (guest /root/... == <rootfs>/root/...), so no shell
 * quoting is ever needed for user text. Only node is invoked in the guest,
 * and every worker is detached, so it survives the proot call returning.
 */
class MetaAutomationRunner(private val installer: RuntimeInstaller) {

    companion object {
        const val SESSION_ID = "meta-automation"
        const val REPO_URL = "https://github.com/sunmughan/meta-automation.git"
        const val BRANCH = "agentic-social-v2"
        const val GUEST_DIR = "/root/meta-automation"
        const val JOB_BROWSER_PORT = 9243
        const val JOB_BROWSER_CDP_URL = "http://127.0.0.1:9243"
        const val AGY_GUEST_PATH = "/root/.local/bin/agy"

        /** Visible-tab bridge URL for a project (9223 + project hash). */
        fun bridgeUrlFor(projectSlug: String?): String =
            "http://127.0.0.1:${bridgePortForProject(projectSlug)}"
    }

    private fun guestDir(): File? =
        installer.installedRuntimeOrNull()?.rootfs?.let { File(it, "root/meta-automation") }

    fun isInstalled(): Boolean =
        guestDir()?.resolve("package.json")?.isFile == true

    fun isConfigured(): Boolean =
        guestDir()?.resolve("private/user-profile.json")?.isFile == true

    /**
     * Clones the repo (or fast-forward pulls an existing clone) and installs
     * only the runtime dependencies. Zero taps beyond the dialog: no
     * version bump, no release, guest only.
     */
    suspend fun install(): Result<Unit> {
        val clone = installer.execGuest(
            "if [ -d $GUEST_DIR/.git ]; then git -C $GUEST_DIR pull --ff-only; " +
                "else git clone -b $BRANCH $REPO_URL $GUEST_DIR; fi",
            timeoutMs = 300_000L,
        )
        if (clone.exitCode != 0) {
            return Result.failure(IllegalStateException("Clone failed: ${clone.output.takeLast(500)}"))
        }
        val deps = installer.execGuest(
            "cd $GUEST_DIR && npm ci --omit=dev || npm install --omit=dev",
            timeoutMs = 600_000L,
        )
        if (deps.exitCode != 0) {
            return Result.failure(IllegalStateException("npm install failed: ${deps.output.takeLast(500)}"))
        }
        return Result.success(Unit)
    }

    /**
     * Writes the dialog answers into the guest and runs the upstream setup
     * non-interactively: onboard always, job setup only for Job mode. The
     * Conzyx .env overrides are upserted after each step, because job setup
     * writes the Termux agy path and must not win.
     */
    suspend fun configure(config: MetaAutomationConfig, bridgeUrl: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val dir = guestDir() ?: return@withContext Result.failure(
                IllegalStateException("Core runtime is not installed"),
            )
            val privateDir = File(dir, "private").apply { mkdirs() }
            File(privateDir, "conzyx-onboard-answers.json")
                .writeText(config.buildOnboardAnswersJson(bridgeUrl))
            val onboard = installer.execGuest(
                "cd $GUEST_DIR && node threads-agent.js onboard --answers private/conzyx-onboard-answers.json",
                timeoutMs = 300_000L,
            )
            if (onboard.exitCode != 0) {
                return@withContext Result.failure(
                    IllegalStateException("Onboard failed: ${onboard.output.takeLast(500)}"),
                )
            }
            upsertEnv(dir, config.buildConzyxEnv(bridgeUrl))
            if (config.autopilotMode == MetaAutomationMode.JOB) {
                File(privateDir, "conzyx-job-answers.json")
                    .writeText(config.buildJobAnswersJson())
                val setup = installer.execGuest(
                    "cd $GUEST_DIR && node scripts/setup-job-engine.js --answers private/conzyx-job-answers.json",
                    timeoutMs = 300_000L,
                )
                if (setup.exitCode != 0) {
                    return@withContext Result.failure(
                        IllegalStateException("Job setup failed: ${setup.output.takeLast(500)}"),
                    )
                }
                upsertEnv(dir, config.buildConzyxEnv(bridgeUrl))
            }
            Result.success(Unit)
        }

    /**
     * Starts the worker detached. Social always drives the visible tab
     * through the bridge. Job drives the dedicated headless Chromix on
     * 9243, unless [onSharedTab] (the user logged in by hand in the visible
     * tab because the headless profile has no login): then it drives the
     * bridge and skips the freelancer-only tab purge.
     */
    suspend fun start(config: MetaAutomationConfig, bridgeUrl: String, onSharedTab: Boolean): Result<Unit> {
        val mode = if (config.autopilotMode == MetaAutomationMode.JOB) "job" else "social"
        val env = buildString {
            append("CONZYX_MODE=1 ")
            append("THREADS_CDP_URL=$bridgeUrl ")
            if (config.autopilotMode == MetaAutomationMode.JOB && onSharedTab) {
                append("JOB_BROWSER_CDP_URL=$bridgeUrl JOB_SKIP_TAB_PURGE=1 ")
            } else {
                append("JOB_BROWSER_CDP_URL=$JOB_BROWSER_CDP_URL ")
            }
        }
        val result = installer.execGuest(
            "cd $GUEST_DIR && $env node scripts/desktop-runner.js --mode=$mode",
            timeoutMs = 180_000L,
        )
        return if (result.exitCode == 0) Result.success(Unit)
        else Result.failure(IllegalStateException("Start failed: ${result.output.takeLast(500)}"))
    }

    /** Stops both workers (SIGTERM then SIGKILL, PID files). */
    suspend fun stop(): Result<Unit> {
        val result = installer.execGuest(
            "cd $GUEST_DIR && node scripts/desktop-runner.js stop",
            timeoutMs = 120_000L,
        )
        return if (result.exitCode == 0) Result.success(Unit)
        else Result.failure(IllegalStateException("Stop failed: ${result.output.takeLast(500)}"))
    }

    /** Worker liveness from the PID files (kill -0, no parsing of prose). */
    suspend fun status(): MetaAutomationStatus {
        val result = installer.execGuest(
            "for f in threads-agent job-agent; do p=$GUEST_DIR/\$f.pid; " +
                "if [ -f \$p ] && kill -0 \$(cat \$p) 2>/dev/null; then echo \"\$f:running:\$(cat \$p)\"; " +
                "else echo \"\$f:stopped\"; fi; done",
            timeoutMs = 60_000L,
        )
        return parseMetaAutomationStatus(result.output)
    }

    /**
     * Social auth report only; never logs in. Exit code 0 means the
     * visible-tab bridge session is authenticated on Threads.
     */
    suspend fun socialAuth(): AuthResult {
        val result = installer.execGuest(
            "cd $GUEST_DIR && node threads-agent.js auth threads",
            timeoutMs = 120_000L,
        )
        return AuthResult(result.exitCode == 0, result.output)
    }

    /**
     * Job auth report only; never logs in. The worker prints one JSON
     * object per platform; Freelancer counts as authenticated when its
     * status is AUTHENTICATED or READY.
     */
    suspend fun jobAuth(): AuthResult {
        val result = installer.execGuest(
            "cd $GUEST_DIR && node job-agent.js auth",
            timeoutMs = 120_000L,
        )
        val authenticated = result.exitCode == 0 &&
            (result.output.contains("\"AUTHENTICATED\"") || result.output.contains("\"READY\""))
        return AuthResult(authenticated, result.output)
    }

    /** Stops the workers (best effort), then deletes the whole guest install. */
    suspend fun uninstall(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { stop() }
        val dir = guestDir() ?: return@withContext Result.success(Unit)
        if (dir.deleteRecursively()) Result.success(Unit)
        else Result.failure(IllegalStateException("Could not delete the install"))
    }

    /** Stops the workers (best effort), then clears saved config answers only. */
    suspend fun resetConfig(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { stop() }
        val dir = guestDir() ?: return@withContext Result.failure(
            IllegalStateException("Core runtime is not installed"),
        )
        metaAutomationConfigFiles(dir).forEach { it.delete() }
        Result.success(Unit)
    }

    private fun upsertEnv(dir: File, values: Map<String, String>) {
        val envFile = File(dir, ".env")
        val current = if (envFile.isFile) envFile.readText() else ""
        envFile.writeText(upsertEnvValues(current, values))
    }
}

data class MetaAutomationStatus(
    val socialRunning: Boolean = false,
    val jobRunning: Boolean = false,
    val socialPid: Int? = null,
    val jobPid: Int? = null,
)

/** One auth inspection: whether the session is logged in, plus raw detail. */
data class AuthResult(
    val authenticated: Boolean,
    val detail: String,
)

/** Saved config answers only: the generated profile, .env and the dialog answer files. Never the code. */
internal fun metaAutomationConfigFiles(dir: File): List<File> = listOf(
    File(dir, ".env"),
    File(dir, "private/user-profile.json"),
    File(dir, "private/conzyx-onboard-answers.json"),
    File(dir, "private/conzyx-job-answers.json"),
)

/** Parses the `threads-agent:running:<pid>` / `job-agent:stopped` status lines. */
internal fun parseMetaAutomationStatus(output: String): MetaAutomationStatus {
    var socialRunning = false
    var jobRunning = false
    var socialPid: Int? = null
    var jobPid: Int? = null
    output.lines().forEach { line ->
        val parts = line.trim().split(":")
        if (parts.size >= 2) {
            when (parts[0]) {
                "threads-agent" -> {
                    socialRunning = parts[1] == "running"
                    socialPid = parts.getOrNull(2)?.toIntOrNull()
                }
                "job-agent" -> {
                    jobRunning = parts[1] == "running"
                    jobPid = parts.getOrNull(2)?.toIntOrNull()
                }
            }
        }
    }
    return MetaAutomationStatus(socialRunning, jobRunning, socialPid, jobPid)
}

/** Replaces existing KEY= lines, appends missing ones, keeps the rest. */
internal fun upsertEnvValues(content: String, values: Map<String, String>): String {
    val remaining = values.toMutableMap()
    // "".lines() is [""] (one phantom blank); an empty file has no lines.
    val base = if (content.isEmpty()) emptyList() else content.lines()
    val out = base.map { line ->
        val key = line.substringBefore("=", "").trim()
        if (key.isNotEmpty() && remaining.containsKey(key)) {
            "$key=${remaining.remove(key)}"
        } else {
            line
        }
    }.toMutableList()
    remaining.forEach { (key, value) -> out.add("$key=$value") }
    return out.joinToString("\n").trimEnd() + "\n"
}
