package com.codeair.mhe.runtime

import com.codeair.mhe.browser.bridgePortForProject
import com.codeair.mhe.browser.refreshWebViewTargetFile
import com.codeair.mhe.browser.sanitizeProjectKey
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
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
        const val AGY_GUEST_PATH = "/root/.local/bin/agy"

        /** Visible-tab bridge URL for a project (9223 + project hash). */
        fun bridgeUrlFor(projectSlug: String?): String =
            "http://127.0.0.1:${bridgePortForProject(projectSlug)}"
    }

    private fun guestDir(): File? =
        installer.installedRuntimeOrNull()?.rootfs?.let { File(it, "root/meta-automation") }

    /**
     * A clone whose npm install failed still leaves package.json behind,
     * so that alone cannot mean installed: the entry script and the
     * installed dependencies must be there too, or the wizard would be
     * offered for a broken install.
     */
    fun isInstalled(): Boolean {
        val dir = guestDir() ?: return false
        return dir.resolve("package.json").isFile &&
            dir.resolve("threads-agent.js").isFile &&
            dir.resolve("node_modules").isDirectory
    }

    fun isConfigured(): Boolean =
        guestDir()?.resolve("private/user-profile.json")?.isFile == true

    /**
     * execGuest throws on timeout (withTimeout) instead of returning a
     * Result, so every guest call goes through here: a timeout or spawn
     * failure becomes a failed Result with the step named, never a throw
     * out of the ViewModel call. Genuine coroutine cancellation still
     * propagates.
     */
    private suspend fun safeExec(label: String, command: String, timeoutMs: Long): Result<GuestCommandResult> {
        return try {
            Result.success(installer.execGuest(command, timeoutMs = timeoutMs))
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("$label timed out after ${timeoutMs}ms", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("$label failed: ${e.message}", e))
        }
    }

    /**
     * Clones the repo (or fast-forward pulls an existing clone) and installs
     * only the runtime dependencies. Zero taps beyond the dialog: no
     * version bump, no release, guest only. A missing core runtime is
     * reported by execGuest (exit -1) and lands here as a failure.
     */
    suspend fun install(): Result<Unit> {
        val clone = safeExec(
            "Clone",
            "if [ -d $GUEST_DIR/.git ]; then git -C $GUEST_DIR pull --ff-only; " +
                "else git clone -b $BRANCH $REPO_URL $GUEST_DIR; fi",
            timeoutMs = 300_000L,
        ).getOrElse { return Result.failure(it) }
        if (clone.exitCode != 0) {
            return Result.failure(IllegalStateException("Clone failed: ${clone.output.takeLast(500)}"))
        }
        val deps = safeExec(
            "npm install",
            "cd $GUEST_DIR && npm ci --omit=dev || npm install --omit=dev",
            timeoutMs = 600_000L,
        ).getOrElse { return Result.failure(it) }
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
            val onboard = safeExec(
                "Onboard",
                "cd $GUEST_DIR && node threads-agent.js onboard --answers private/conzyx-onboard-answers.json",
                timeoutMs = 300_000L,
            ).getOrElse { return@withContext Result.failure(it) }
            if (onboard.exitCode != 0) {
                return@withContext Result.failure(
                    IllegalStateException("Onboard failed: ${onboard.output.takeLast(500)}"),
                )
            }
            upsertEnv(dir, config.buildConzyxEnv(bridgeUrl))
            if (config.autopilotMode == MetaAutomationMode.JOB) {
                File(privateDir, "conzyx-job-answers.json")
                    .writeText(config.buildJobAnswersJson())
                val setup = safeExec(
                    "Job setup",
                    "cd $GUEST_DIR && node scripts/setup-job-engine.js --answers private/conzyx-job-answers.json",
                    timeoutMs = 300_000L,
                ).getOrElse { return@withContext Result.failure(it) }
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
     * Starts the worker detached. Every mode drives the visible tab
     * through the bridge: no CDP work ever runs on a hidden browser,
     * so the user watches each step live in the app browser tab.
     * JOB_SKIP_TAB_PURGE stays on for Job mode so the freelancer-only
     * tab purge never closes the user's own tabs on the shared tab.
     */
    suspend fun start(config: MetaAutomationConfig, bridgeUrl: String): Result<Unit> {
        val mode = if (config.autopilotMode == MetaAutomationMode.JOB) "job" else "social"
        val env = buildString {
            append("CONZYX_MODE=1 ")
            append("THREADS_CDP_URL=$bridgeUrl ")
            append("JOB_BROWSER_CDP_URL=$bridgeUrl JOB_SKIP_TAB_PURGE=1 ")
        }
        val result = safeExec(
            "Start",
            "cd $GUEST_DIR && $env node scripts/desktop-runner.js --mode=$mode",
            timeoutMs = 180_000L,
        ).getOrElse { return Result.failure(it) }
        return if (result.exitCode == 0) Result.success(Unit)
        else Result.failure(IllegalStateException("Start failed: ${result.output.takeLast(500)}"))
    }

    /** Stops both workers (SIGTERM then SIGKILL, PID files). */
    suspend fun stop(): Result<Unit> {
        val result = safeExec(
            "Stop",
            "cd $GUEST_DIR && node scripts/desktop-runner.js stop",
            timeoutMs = 120_000L,
        ).getOrElse { return Result.failure(it) }
        return if (result.exitCode == 0) Result.success(Unit)
        else Result.failure(IllegalStateException("Stop failed: ${result.output.takeLast(500)}"))
    }

    /** Worker liveness from the PID files (kill -0, no parsing of prose). */
    suspend fun status(): MetaAutomationStatus {
        val result = safeExec(
            "Status",
            "for f in threads-agent job-agent; do p=$GUEST_DIR/\$f.pid; " +
                "if [ -f \$p ] && kill -0 \$(cat \$p) 2>/dev/null; then echo \"\$f:running:\$(cat \$p)\"; " +
                "else echo \"\$f:stopped\"; fi; done",
            timeoutMs = 60_000L,
        ).getOrNull() ?: return MetaAutomationStatus()
        return parseMetaAutomationStatus(result.output)
    }

    /**
     * Social auth report only; never logs in. Exit code 0 means the
     * visible-tab bridge session is authenticated on Threads.
     */
    suspend fun socialAuth(): AuthResult {
        val result = safeExec(
            "Threads auth check",
            "cd $GUEST_DIR && node threads-agent.js auth threads",
            timeoutMs = 120_000L,
        ).getOrElse { return AuthResult(false, it.message ?: "Threads auth check failed") }
        return AuthResult(result.exitCode == 0, result.output)
    }

    /**
     * Facebook auth report only; never logs in. The upstream script
     * already supports it (`threads-agent.js auth facebook`, exit 0 when
     * the bridge session is authenticated), same as the Threads check.
     */
    suspend fun facebookAuth(): AuthResult {
        val result = safeExec(
            "Facebook auth check",
            "cd $GUEST_DIR && node threads-agent.js auth facebook",
            timeoutMs = 120_000L,
        ).getOrElse { return AuthResult(false, it.message ?: "Facebook auth check failed") }
        return AuthResult(result.exitCode == 0, result.output)
    }

    /**
     * LinkedIn auth report only; never logs in. The upstream script
     * already supports it (`threads-agent.js auth linkedin`, exit 0 when
     * the bridge session is authenticated), same as the Threads check.
     */
    suspend fun linkedinAuth(): AuthResult {
        val result = safeExec(
            "LinkedIn auth check",
            "cd $GUEST_DIR && node threads-agent.js auth linkedin",
            timeoutMs = 120_000L,
        ).getOrElse { return AuthResult(false, it.message ?: "LinkedIn auth check failed") }
        return AuthResult(result.exitCode == 0, result.output)
    }

    /**
     * Attaches the visible browser tab bridge before any worker starts,
     * the same `pocket-browser attach` chat agents use: it refreshes the
     * discovery file from the live WebView, starts the bridge on this
     * project's port and verifies the tab over CDP. A failure names the
     * real cause (no tab open, discovery stale, bridge dead) and the
     * caller must not start.
     */
    suspend fun ensureBridge(projectSlug: String?): Result<Unit> {
        val rootfs = installer.installedRuntimeOrNull()?.rootfs
            ?: return Result.failure(IllegalStateException("Core runtime is not installed"))
        // Best effort: refresh discovery so attach finds the live tab.
        // If this finds nothing, attach below reports the real reason.
        withContext(Dispatchers.IO) {
            runCatching { refreshWebViewTargetFile(File(rootfs, "tmp"), null, projectSlug) }
        }
        val key = sanitizeProjectKey(projectSlug)
        val projectArg = if (key.isBlank()) "" else " --project $key"
        val result = safeExec(
            "Bridge attach",
            "cd $GUEST_DIR && pocket-browser attach$projectArg",
            timeoutMs = 120_000L,
        ).getOrElse { return Result.failure(it) }
        return if (result.exitCode == 0) Result.success(Unit)
        else Result.failure(IllegalStateException("Attach failed: ${result.output.takeLast(500)}"))
    }

    /**
     * Job auth report only; never logs in. The worker prints one JSON
     * object per platform; Freelancer counts as authenticated when its
     * status is AUTHENTICATED or READY.
     */
    suspend fun jobAuth(): AuthResult {
        val result = safeExec(
            "Job auth check",
            "cd $GUEST_DIR && node job-agent.js auth",
            timeoutMs = 120_000L,
        ).getOrElse { return AuthResult(false, it.message ?: "Job auth check failed") }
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

/**
 * Social platforms to auth-check, in order, from the wizard's enabled
 * platforms value. Defaults to all three; an empty or unknown value
 * falls back to Threads only so Start never demands a login the user
 * did not enable.
 */
internal fun socialAuthPlatforms(platforms: String): List<String> {
    val wanted = platforms.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
    val selected = listOf("threads", "facebook", "linkedin").filter { it in wanted }
    return if (selected.isEmpty()) listOf("threads") else selected
}

/** Display name and hand-login URL for one social platform key. */
internal fun socialPlatformLogin(platform: String): Pair<String, String> = when (platform) {
    "facebook" -> "Facebook" to "https://www.facebook.com/login"
    "linkedin" -> "LinkedIn" to "https://www.linkedin.com/login"
    else -> "Threads" to "https://www.threads.net/login"
}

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
