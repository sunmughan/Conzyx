package com.codeair.mhe.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.model.META_POLL_INTERVAL_SECONDS
import com.codeair.mhe.runtime.MetaAutomationConfig
import com.codeair.mhe.runtime.MetaAutomationMode
import com.codeair.mhe.runtime.MetaAutomationRunner
import com.codeair.mhe.runtime.MetaAutomationStatus
import com.codeair.mhe.runtime.RuntimeExecutionService
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.runtime.RuntimeTaskController
import com.codeair.mhe.runtime.socialAuthPlatforms
import com.codeair.mhe.runtime.socialPlatformLogin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MetaAutomationPhase {
    NOT_INSTALLED,
    INSTALLING,
    CONFIGURING,
    READY,
    WAITING_LOGIN,
    RUNNING,
    STOPPING,
    ERROR,
}

/** Which step Try again retries after a failure. */
private enum class LastFailedStep { INSTALL, CONFIGURE, START, STOP }

data class MetaAutomationUiState(
    val phase: MetaAutomationPhase = MetaAutomationPhase.NOT_INSTALLED,
    val config: MetaAutomationConfig = MetaAutomationConfig(),
    val questionIndex: Int = 0,
    val busy: Boolean = false,
    val message: String? = null,
    val status: MetaAutomationStatus? = null,
    val loginUrl: String? = null,
    val loginHint: String? = null,
    /** Wall time of the last successful status poll, null before the first one. */
    val lastPollMillis: Long? = null,
    /** How many status polls have errored since the dialog opened. */
    val pollErrorCount: Int = 0,
) {
    val questions get() = config.questions()
    val currentQuestion get() = questions.getOrNull(questionIndex)
    val isLastQuestion get() = questionIndex >= questions.size - 1
}

/**
 * Meta Automation dialog state machine. The guest work lives in
 * [MetaAutomationRunner]; this class only drives phases, the wizard, the
 * foreground service session and the stop action.
 *
 * Login is always by hand in the visible browser tab: auth checks only
 * report status, they never log in. Social and Job both run on the
 * visible tab, so the user watches every step live.
 */
class MetaAutomationViewModel(application: Application) : AndroidViewModel(application) {

    private val installer = RuntimeInstaller(application)
    private val runner = MetaAutomationRunner(installer)

    private val _state = MutableStateFlow(MetaAutomationUiState())
    val state: StateFlow<MetaAutomationUiState> = _state.asStateFlow()

    private var projectSlug: String? = null
    private var projectName: String? = null
    private var pollJob: Job? = null
    private var pollStartedAtMs: Long = 0L

    /** The step Try again retries (install / configure / start / stop). */
    private var lastFailedStep: LastFailedStep? = null

    private val bridgeUrl get() = MetaAutomationRunner.bridgeUrlFor(projectSlug)

    fun bind(projectSlug: String?, projectName: String?) {
        this.projectSlug = projectSlug
        this.projectName = projectName
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            // Reopening the dialog while a worker runs must not reset the
            // phase to READY: the user would see Start again and a second
            // Start could launch a duplicate worker.
            val currentPhase = _state.value.phase
            if (currentPhase == MetaAutomationPhase.RUNNING ||
                currentPhase == MetaAutomationPhase.STOPPING
            ) {
                pollStatusOnce()
                return@launch
            }
            val phase = when {
                !runner.isInstalled() -> MetaAutomationPhase.NOT_INSTALLED
                !runner.isConfigured() -> MetaAutomationPhase.CONFIGURING
                else -> MetaAutomationPhase.READY
            }
            _state.update { it.copy(phase = phase, message = null) }
            if (phase == MetaAutomationPhase.READY) pollStatusOnce()
        }
    }

    /** Retries the step that last failed (install / configure / start / stop); plain refresh when nothing failed. */
    fun tryAgain() {
        when (lastFailedStep) {
            LastFailedStep.INSTALL -> install()
            LastFailedStep.CONFIGURE -> finishConfigure(_state.value.config)
            LastFailedStep.START -> start()
            LastFailedStep.STOP -> stop()
            null -> refresh()
        }
    }

    fun install() {
        viewModelScope.launch {
            _state.update { it.copy(phase = MetaAutomationPhase.INSTALLING, busy = true, message = null) }
            runner.install()
                .onSuccess {
                    lastFailedStep = null
                    _state.update { it.copy(phase = MetaAutomationPhase.CONFIGURING, busy = false, questionIndex = 0) }
                }
                .onFailure { error ->
                    lastFailedStep = LastFailedStep.INSTALL
                    _state.update { it.copy(phase = MetaAutomationPhase.ERROR, busy = false, message = error.message) }
                }
        }
    }

    /** One wizard answer confirmed; advances, or finishes on the last one. */
    fun answer(value: String) {
        val current = _state.value
        val question = current.currentQuestion ?: return
        val nextConfig = current.config.withAnswer(question.key, value)
        val questions = nextConfig.questions()
        if (current.isLastQuestion) {
            finishConfigure(nextConfig)
        } else {
            _state.update {
                it.copy(config = nextConfig, questionIndex = (current.questionIndex + 1).coerceAtMost(questions.size - 1))
            }
        }
    }

    fun back() {
        _state.update { it.copy(questionIndex = (it.questionIndex - 1).coerceAtLeast(0)) }
    }

    /** Accept every prefilled default and finish the wizard. */
    fun acceptAllDefaults() {
        finishConfigure(_state.value.config)
    }

    fun reconfigure() {
        _state.update { it.copy(phase = MetaAutomationPhase.CONFIGURING, questionIndex = 0, message = null) }
    }

    private fun finishConfigure(config: MetaAutomationConfig) {
        viewModelScope.launch {
            _state.update { it.copy(config = config, busy = true, message = null) }
            runner.configure(config, bridgeUrl)
                .onSuccess {
                    lastFailedStep = null
                    _state.update { it.copy(phase = MetaAutomationPhase.READY, busy = false) }
                    pollStatusOnce()
                }
                .onFailure { error ->
                    lastFailedStep = LastFailedStep.CONFIGURE
                    _state.update { it.copy(phase = MetaAutomationPhase.ERROR, busy = false, message = error.message) }
                }
        }
    }

    fun start() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            if (!ensureBridgeReady()) return@launch
            val isJob = _state.value.config.autopilotMode == MetaAutomationMode.JOB
            if (isJob) {
                val auth = runner.jobAuth()
                if (auth.authenticated) {
                    startWorker()
                } else {
                    showWaitingLogin(
                        loginUrl = "https://www.freelancer.com/login",
                        loginHint = "Log in to Freelancer in the browser tab, then tap Continue. " +
                            "The job worker runs on this visible tab, so you can watch every step live.",
                    )
                }
            } else {
                val missing = checkSocialAuth()
                if (missing.isEmpty()) {
                    startWorker()
                } else {
                    val names = missing.joinToString(", ") { socialPlatformLogin(it).first }
                    val (firstName, firstUrl) = socialPlatformLogin(missing.first())
                    showWaitingLogin(
                        loginUrl = firstUrl,
                        loginHint = "Not logged in: $names. Log in to $firstName in the browser tab, " +
                            "then tap Continue. The worker drives the tab you are looking at.",
                    )
                }
            }
        }
    }

    /** Re-checks auth after the hand login, then starts the worker. */
    fun continueAfterLogin() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            if (!ensureBridgeReady()) return@launch
            val isJob = _state.value.config.autopilotMode == MetaAutomationMode.JOB
            if (isJob) {
                val auth = runner.jobAuth()
                if (auth.authenticated) {
                    startWorker()
                } else {
                    _state.update {
                        it.copy(
                            busy = false,
                            message = "Still not logged in. Log in in the browser tab, then tap Continue.",
                        )
                    }
                }
            } else {
                val missing = checkSocialAuth()
                if (missing.isEmpty()) {
                    startWorker()
                } else {
                    val names = missing.joinToString(", ") { socialPlatformLogin(it).first }
                    _state.update {
                        it.copy(
                            busy = false,
                            message = "Still not logged in: $names. Log in in the browser tab, then tap Continue.",
                        )
                    }
                }
            }
        }
    }

    private fun showWaitingLogin(loginUrl: String, loginHint: String) {
        _state.update {
            it.copy(
                phase = MetaAutomationPhase.WAITING_LOGIN,
                busy = false,
                loginUrl = loginUrl,
                loginHint = loginHint,
            )
        }
    }

    /** Social auth for every enabled platform; returns the keys not logged in. */
    private suspend fun checkSocialAuth(): List<String> {
        val missing = mutableListOf<String>()
        for (platform in socialAuthPlatforms(_state.value.config.platforms)) {
            val authenticated = when (platform) {
                "facebook" -> runner.facebookAuth().authenticated
                "linkedin" -> runner.linkedinAuth().authenticated
                else -> runner.socialAuth().authenticated
            }
            if (!authenticated) missing += platform
        }
        return missing
    }

    /**
     * Bridge preflight: the visible-tab bridge must exist before any
     * auth check or worker start. If the browser-drive toggle is off,
     * Start is blocked with a warning naming the setting; if attach
     * fails, the real failure is shown and nothing starts.
     */
    private suspend fun ensureBridgeReady(): Boolean {
        val app = getApplication<Application>()
        if (!AppPreferences(app).agentBrowserDriveEnabled) {
            lastFailedStep = LastFailedStep.START
            _state.update {
                it.copy(
                    phase = MetaAutomationPhase.ERROR,
                    busy = false,
                    message = "Browser drive is off. Turn on \"Let agents drive the browser tab\" " +
                        "in Settings, then tap Try again.",
                )
            }
            return false
        }
        return runner.ensureBridge(projectSlug)
            .onFailure { error ->
                lastFailedStep = LastFailedStep.START
                _state.update {
                    it.copy(
                        phase = MetaAutomationPhase.ERROR,
                        busy = false,
                        message = "Could not attach to the browser tab: ${error.message}",
                    )
                }
            }.isSuccess
    }

    private suspend fun startWorker() {
        val config = _state.value.config
        runner.start(config, bridgeUrl)
            .onSuccess {
                lastFailedStep = null
                _state.update { it.copy(phase = MetaAutomationPhase.RUNNING, busy = false, message = null) }
                startForegroundSession()
                RuntimeTaskController.registerStop(MetaAutomationRunner.SESSION_ID) { stopFromNotification() }
                startPolling()
            }
            .onFailure { error ->
                lastFailedStep = LastFailedStep.START
                _state.update { it.copy(phase = MetaAutomationPhase.ERROR, busy = false, message = error.message) }
            }
    }

    fun stop() {
        viewModelScope.launch {
            _state.update { it.copy(phase = MetaAutomationPhase.STOPPING, busy = true) }
            handleStopResult(runner.stop())
        }
    }

    private fun stopFromNotification() {
        viewModelScope.launch {
            handleStopResult(runner.stop())
        }
    }

    /**
     * A failed stop never shows Stopped: the worker may still be running,
     * so the error is shown and Try again retries the stop. A timeout
     * cannot leave the phase stuck on STOPPING: Runner.stop returns a
     * Result instead of throwing.
     */
    private fun handleStopResult(result: Result<Unit>) {
        result
            .onSuccess { finishStop() }
            .onFailure { error ->
                lastFailedStep = LastFailedStep.STOP
                _state.update {
                    it.copy(phase = MetaAutomationPhase.ERROR, busy = false, message = "Stop failed: ${error.message}")
                }
            }
    }

    /** Stops any workers, deletes the guest install, back to a fresh Install. */
    fun uninstall() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = "Uninstalling…") }
            runner.uninstall()
                .onSuccess {
                    clearRunSession()
                    _state.update {
                        it.copy(
                            phase = MetaAutomationPhase.NOT_INSTALLED,
                            config = MetaAutomationConfig(),
                            busy = false,
                            message = "Uninstalled. Tap Install for a fresh install.",
                            status = null,
                        )
                    }
                }
                .onFailure { error ->
                    // Keep the run session: the install may still be there
                    // and the worker may still be running, so the user
                    // stays on the current screen with the real error.
                    _state.update { it.copy(busy = false, message = "Uninstall failed: ${error.message}") }
                }
        }
    }

    /** Stops any workers, clears the saved answers to the prefilled defaults, restarts the wizard. */
    fun reset() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = "Resetting…") }
            runner.resetConfig()
                .onSuccess {
                    clearRunSession()
                    _state.update {
                        it.copy(
                            phase = MetaAutomationPhase.CONFIGURING,
                            config = MetaAutomationConfig(),
                            questionIndex = 0,
                            busy = false,
                            message = null,
                            status = null,
                        )
                    }
                }
                .onFailure { error ->
                    clearRunSession()
                    _state.update { it.copy(busy = false, message = "Reset failed: ${error.message}") }
                }
        }
    }

    private fun finishStop() {
        clearRunSession()
        _state.update { it.copy(phase = MetaAutomationPhase.READY, busy = false, message = "Stopped.") }
        viewModelScope.launch { pollStatusOnce() }
    }

    private fun clearRunSession() {
        pollJob?.cancel()
        pollJob = null
        RuntimeTaskController.unregisterStop(MetaAutomationRunner.SESSION_ID)
        cancelForegroundSession()
    }

    private suspend fun pollStatusOnce() {
        runCatching { runner.status() }
            .onSuccess { status ->
                _state.update { it.copy(status = status, lastPollMillis = System.currentTimeMillis()) }
            }
            .onFailure {
                _state.update { it.copy(pollErrorCount = it.pollErrorCount + 1) }
            }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollStartedAtMs = System.currentTimeMillis()
        pollJob = viewModelScope.launch {
            while (true) {
                delay(META_POLL_INTERVAL_SECONDS * 1000L)
                val status = runCatching { runner.status() }.onFailure {
                    _state.update { it.copy(pollErrorCount = it.pollErrorCount + 1) }
                }.getOrNull() ?: continue
                _state.update { it.copy(status = status, lastPollMillis = System.currentTimeMillis()) }
                if (!status.socialRunning && !status.jobRunning) {
                    // Grace period: the PID file may not be written yet
                    // right after start, so never end a healthy run on
                    // an early empty poll. Two polls at the 30s interval.
                    if (System.currentTimeMillis() - pollStartedAtMs < 60_000L) continue
                    // Worker died on its own: drop the session, show Ready.
                    pollJob?.cancel()
                    RuntimeTaskController.unregisterStop(MetaAutomationRunner.SESSION_ID)
                    cancelForegroundSession()
                    _state.update { it.copy(phase = MetaAutomationPhase.READY, message = "Worker stopped.") }
                    break
                }
            }
        }
    }

    private fun startForegroundSession() {
        val context = getApplication<Application>()
        ContextCompat.startForegroundService(
            context,
            Intent(context, RuntimeExecutionService::class.java)
                .setAction(RuntimeExecutionService.ACTION_START)
                .putExtra(RuntimeExecutionService.EXTRA_PROJECT_NAME, projectName ?: "your project")
                .putExtra(RuntimeExecutionService.EXTRA_AGENT_NAME, "Meta Automation")
                .putExtra(RuntimeExecutionService.EXTRA_DETAIL, "Meta Automation is running in ${projectName ?: "your project"}")
                .putExtra(RuntimeExecutionService.EXTRA_CAN_STOP, true)
                .putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, MetaAutomationRunner.SESSION_ID),
        )
    }

    private fun cancelForegroundSession() {
        val context = getApplication<Application>()
        runCatching {
            context.startService(
                Intent(context, RuntimeExecutionService::class.java)
                    .setAction(RuntimeExecutionService.ACTION_CANCELLED)
                    .putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, MetaAutomationRunner.SESSION_ID),
            )
        }
    }
}
