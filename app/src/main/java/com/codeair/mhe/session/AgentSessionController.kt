package com.codeair.mhe.session

import android.content.Context
import com.codeair.mhe.model.ActiveRoadmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AgentSessionDomainState(
    val activeSessions: Map<String, PersistedAgentSession> = emptyMap(),
    val interruptedSessions: List<PersistedAgentSession> = emptyList(),
    val sessionRoadmaps: Map<String, ActiveRoadmap?> = emptyMap(),
    val lastError: String? = null,
)

class AgentSessionController(
    private val sessionManager: AgentSessionManager,
) {
    /** Testable seam: production passes the app-owned manager; tests pass a temp-dir manager. */
    constructor(context: Context) : this(AgentSessionManager(context))

    private val _state = MutableStateFlow(AgentSessionDomainState())
    val state: StateFlow<AgentSessionDomainState> = _state.asStateFlow()

    // Phase 5 (mobile command center): archived session history, newest
    // first, kept live so the command center never shows a stale list.
    private val _history = MutableStateFlow<List<PersistedAgentSession>>(emptyList())
    val history: StateFlow<List<PersistedAgentSession>> = _history.asStateFlow()

    init {
        val interrupted = sessionManager.detectInterruptedSessions()
        if (interrupted.isNotEmpty()) {
            _state.update { it.copy(interruptedSessions = interrupted) }
        }
        refreshHistory()
    }

    private fun refreshHistory() {
        _history.value = sessionManager.listSessionHistory()
    }

    fun startSession(
        sessionId: String,
        projectId: String,
        projectTitle: String,
        chatId: String,
        prompt: String,
        roadmap: ActiveRoadmap? = null,
        roleId: String? = null,
    ) {
        sessionManager.recordSessionStart(
            sessionId = sessionId,
            projectId = projectId,
            projectTitle = projectTitle,
            chatId = chatId,
            prompt = prompt,
            roadmap = roadmap,
            roleId = roleId,
        )
        val prior = if (chatId.isBlank()) null else _history.value
            .firstOrNull { it.projectId == projectId && it.chatId == chatId }
        val session = PersistedAgentSession(
            sessionId = sessionId,
            projectId = projectId,
            projectTitle = projectTitle,
            chatId = chatId,
            initialPrompt = prompt,
            startedAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            status = AgentSessionStatus.RUNNING,
            activeRoadmap = roadmap,
            roleId = roleId,
            pinned = prior?.pinned ?: false,
            archived = prior?.archived ?: false,
        )
        _state.update {
            it.copy(
                activeSessions = it.activeSessions + (sessionId to session),
                interruptedSessions = it.interruptedSessions.filterNot { s -> s.sessionId == sessionId },
                sessionRoadmaps = it.sessionRoadmaps + (sessionId to roadmap),
                lastError = null,
            )
        }
    }

    fun updateProgress(sessionId: String, roadmap: ActiveRoadmap?, summary: String? = null) {
        sessionManager.updateSessionProgress(sessionId, roadmap, summary)
        _state.update {
            val current = it.activeSessions[sessionId]
            it.copy(
                sessionRoadmaps = it.sessionRoadmaps + (sessionId to (roadmap ?: it.sessionRoadmaps[sessionId])),
                activeSessions = if (current == null) it.activeSessions else it.activeSessions + (sessionId to current.copy(
                    updatedAt = System.currentTimeMillis(),
                    activeRoadmap = roadmap ?: current.activeRoadmap,
                    summary = summary ?: current.summary,
                )),
            )
        }
    }

    fun completeSession(sessionId: String, summary: String? = null) {
        sessionManager.recordSessionCompleted(sessionId, summary)
        refreshHistory()
        _state.update {
            it.copy(
                activeSessions = it.activeSessions - sessionId,
                sessionRoadmaps = it.sessionRoadmaps - sessionId,
                lastError = null,
            )
        }
    }

    fun failSession(sessionId: String, reason: String) {
        sessionManager.recordSessionFailed(sessionId, reason)
        refreshHistory()
        _state.update {
            it.copy(
                activeSessions = it.activeSessions - sessionId,
                sessionRoadmaps = it.sessionRoadmaps - sessionId,
                lastError = reason,
            )
        }
    }

    fun cancelSession(sessionId: String) {
        sessionManager.recordSessionCancelled(sessionId)
        refreshHistory()
        _state.update {
            it.copy(
                activeSessions = it.activeSessions - sessionId,
                sessionRoadmaps = it.sessionRoadmaps - sessionId,
                lastError = "Cancelled by user",
            )
        }
    }

    fun timeoutSession(sessionId: String, timeoutMs: Long) {
        sessionManager.recordSessionTimeout(sessionId, timeoutMs)
        refreshHistory()
        _state.update {
            it.copy(
                activeSessions = it.activeSessions - sessionId,
                sessionRoadmaps = it.sessionRoadmaps - sessionId,
                lastError = "Session timed out",
            )
        }
    }

    fun dismissInterruptedSession(sessionId: String) {
        sessionManager.clearActiveSession(sessionId)
        _state.update { it.copy(interruptedSessions = it.interruptedSessions.filterNot { s -> s.sessionId == sessionId }) }
    }

    fun sessionProjectId(sessionId: String): String? =
        _state.value.activeSessions[sessionId]?.projectId
            ?: _state.value.interruptedSessions.firstOrNull { it.sessionId == sessionId }?.projectId

    /** Chat that owns a session (multi-chat concurrency routing). */
    fun sessionChatId(sessionId: String): String? =
        _state.value.activeSessions[sessionId]?.chatId
            ?: _state.value.interruptedSessions.firstOrNull { it.sessionId == sessionId }?.chatId

    fun renameSession(sessionId: String, newTitle: String): Boolean {
        val changed = sessionManager.renameSession(sessionId, newTitle)
        if (changed) {
            refreshHistory()
            _state.update { current ->
                current.copy(
                    activeSessions = current.activeSessions.mapValues { (_, s) ->
                        if (s.sessionId == sessionId) s.copy(displayTitle = newTitle.trim()) else s
                    },
                    interruptedSessions = current.interruptedSessions.map { s ->
                        if (s.sessionId == sessionId) s.copy(displayTitle = newTitle.trim()) else s
                    },
                )
            }
        }
        return changed
    }

    /** Pins or archives a whole chat from Recents. See manager setChatFlags. */
    fun setChatFlags(
        session: PersistedAgentSession,
        pinned: Boolean? = null,
        archived: Boolean? = null,
    ): Boolean {
        val changed = sessionManager.setChatFlags(
            sessionId = session.sessionId,
            projectId = session.projectId,
            chatId = session.chatId,
            pinned = pinned,
            archived = archived,
        )
        if (changed > 0) {
            refreshHistory()
            _state.update { current ->
                fun matches(s: PersistedAgentSession): Boolean =
                    if (session.chatId.isBlank()) s.sessionId == session.sessionId
                    else s.projectId == session.projectId && s.chatId == session.chatId
                fun updated(s: PersistedAgentSession): PersistedAgentSession = s.copy(
                    pinned = pinned ?: s.pinned,
                    archived = archived ?: s.archived,
                )
                current.copy(
                    activeSessions = current.activeSessions.mapValues { (_, s) ->
                        if (matches(s)) updated(s) else s
                    },
                    interruptedSessions = current.interruptedSessions.map { s ->
                        if (matches(s)) updated(s) else s
                    },
                )
            }
        }
        return changed > 0
    }

    fun deleteSession(sessionId: String): Boolean {
        val deleted = sessionManager.deleteSession(sessionId)
        if (deleted) {
            refreshHistory()
            _state.update { current ->
                current.copy(
                    activeSessions = current.activeSessions - sessionId,
                    interruptedSessions = current.interruptedSessions.filterNot { it.sessionId == sessionId },
                    sessionRoadmaps = current.sessionRoadmaps - sessionId,
                )
            }
        }
        return deleted
    }

    fun listHistory(): List<PersistedAgentSession> = sessionManager.listSessionHistory()

    fun cleanupOldSessions(days: Int = 14): Int = sessionManager.cleanupOldSessions(days)
}
