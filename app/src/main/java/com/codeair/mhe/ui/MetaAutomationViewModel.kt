package com.codeair.mhe.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.codeair.mhe.runtime.MetaAutomationConfig
import com.codeair.mhe.runtime.MetaAutomationMode
import com.codeair.mhe.runtime.MetaAutomationRunner
import com.codeair.mhe.runtime.MetaAutomationStatus
import com.codeair.mhe.runtime.RuntimeExecutionService
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.runtime.RuntimeTaskController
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

data class MetaAutomationUiState(
    val phase: MetaAutomationPhase = MetaAutomationPhase.NOT_INSTALLED,
    val config: MetaAutomationConfig = MetaAutomationConfig(),
    val questionIndex: Int = 0,
    val busy: Boolean = false,
    val message: String? = null,
    val status: MetaAutomationStatus? = null,
    val loginUrl: String? = null,
    val loginHint: String? = null,
    val onSharedTab: Boolean = false,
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
 * report status, they never log in. Social runs on the visible tab; Job
 * runs on the dedicated headless Chromix, or on the visible tab when the
 * user just logged in there by hand (headless has no login of its own).
 */
class MetaAutomationViewModel(application: Application) : AndroidViewModel(application) {

    private val installer = RuntimeInstaller(application)
    private val runner = MetaAutomationRunner(installer)

    private val _state = MutableStateFlow(MetaAutomationUiState())
    val state: StateFlow<MetaAutomationUiState> = _state.asStateFlow()

    private var projectSlug: String? = null
    private var projectName: String? = null
    private var pollJob: Job? = null

    private val bridgeUrl get() = MetaAutomationRunner.bridgeUrlFor(projectSlug)

    fun bind(projectSlug: String?, projectName: String?) {
        this.projectSlug = projectSlug
        this.projectName = projectName
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val phase = when {
                !runner.isInstalled() -> MetaAutomationPhase.NOT_INSTALLED
                !runner.isConfigured() -> MetaAutomationPhase.CONFIGURING
                else -> MetaAutomationPhase.READY
            }
            _state.update { it.copy(phase = phase, message = null) }
            if (phase == MetaAutomationPhase.READY) pollStatusOnce()
        }
    }

    fun install() {
        viewModelScope.launch {
            _state.update { it.copy(phase = MetaAutomationPhase.INSTALLING, busy = true, message = null) }
            runner.install()
                .onSuccess {
                    _state.update { it.copy(phase = MetaAutomationPhase.CONFIGURING, busy = false, questionIndex = 0) }
                }
                .onFailure { error ->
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
                    _state.update { it.copy(phase = MetaAutomationPhase.READY, busy = false) }
                    pollStatusOnce()
                }
                .onFailure { error ->
                    _state.update { it.copy(phase = MetaAutomationPhase.ERROR, busy = false, message = error.message) }
                }
        }
    }

    fun start() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val isJob = _state.value.config.autopilotMode == MetaAutomationMode.JOB
            val auth = if (isJob) runner.jobAuth() else runner.socialAuth()
            if (auth.authenticated) {
                startWorker(onSharedTab = false)
            } else {
                _state.update {
                    it.copy(
                        phase = MetaAutomationPhase.WAITING_LOGIN,
                        busy = false,
                        loginUrl = if (isJob) "https://www.freelancer.com/login" else "https://www.threads.net/login",
                        loginHint = if (isJob) {
                            "Log in to Freelancer in the browser tab, then tap Continue. " +
                                "The job worker will run on this tab, because the headless browser has no login of its own."
                        } else {
                            "Log in to Threads in the browser tab, then tap Continue. " +
                                "The worker drives the tab you are looking at."
                        },
                        onSharedTab = isJob,
                    )
                }
            }
        }
    }

    /** Re-checks auth after the hand login, then starts the worker. */
    fun continueAfterLogin() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val isJob = _state.value.config.autopilotMode == MetaAutomationMode.JOB
            val auth = if (isJob) runner.jobAuth() else runner.socialAuth()
            if (auth.authenticated) {
                startWorker(onSharedTab = _state.value.onSharedTab)
            } else {
                _state.update {
                    it.copy(
                        busy = false,
                        message = "Still not logged in. Log in in the browser tab, then tap Continue.",
                    )
                }
            }
        }
    }

    private suspend fun startWorker(onSharedTab: Boolean) {
        val config = _state.value.config
        runner.start(config, bridgeUrl, onSharedTab)
            .onSuccess {
                _state.update { it.copy(phase = MetaAutomationPhase.RUNNING, busy = false, onSharedTab = onSharedTab, message = null) }
                startForegroundSession()
                RuntimeTaskController.registerStop(MetaAutomationRunner.SESSION_ID) { stopFromNotification() }
                startPolling()
            }
            .onFailure { error ->
                _state.update { it.copy(phase = MetaAutomationPhase.ERROR, busy = false, message = error.message) }
            }
    }

    fun stop() {
        viewModelScope.launch {
            _state.update { it.copy(phase = MetaAutomationPhase.STOPPING, busy = true) }
            runner.stop()
            finishStop()
        }
    }

    private fun stopFromNotification() {
        viewModelScope.launch {
            runner.stop()
            finishStop()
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
                    clearRunSession()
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
        runCatching { runner.status() }.onSuccess { status ->
            _state.update { it.copy(status = status) }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (true) {
                delay(15_000L)
                val status = runCatching { runner.status() }.getOrNull() ?: continue
                _state.update { it.copy(status = status) }
                if (!status.socialRunning && !status.jobRunning) {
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
