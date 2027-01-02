package com.codeair.mhe.session

import android.content.Context
import com.codeair.mhe.AppCrashLogger
import com.codeair.mhe.model.ActiveRoadmap
import com.codeair.mhe.model.RoadmapStep
import com.codeair.mhe.model.StepStatus
import com.codeair.mhe.workspace.SafeFileOps
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class AgentSessionStatus {
    RUNNING,
    COMPLETED,
    FAILED,
    INTERRUPTED,
}

data class PersistedAgentSession(
    val sessionId: String,
    val projectId: String,
    val projectTitle: String,
    val chatId: String,
    val initialPrompt: String,
    val startedAt: Long,
    val updatedAt: Long,
    val status: AgentSessionStatus,
    val activeRoadmap: ActiveRoadmap? = null,
    val summary: String? = null,
    /** Role agent that ran this session, so detail screens can show real per-role runs. Null = plain run. */
    val roleId: String? = null,
    /** User renamed title shown in Recents. Null falls back to initialPrompt. */
    val displayTitle: String? = null,
    /** Chat level flag mirrored on every session of the chat: pinned on top of Recents. */
    val pinned: Boolean = false,
    /** Chat level flag mirrored on every session of the chat: hidden from Recents, found by search. */
    val archived: Boolean = false,
) {
    val recentTitle: String get() = displayTitle?.takeIf { it.isNotBlank() } ?: initialPrompt.ifBlank { projectTitle }
}

class AgentSessionManager(private val baseSessionsDir: File) {

    private var lastTimestampMillis = 0L

    /** Monotonic timestamps keep newest-first history stable within one millisecond. */
    @Synchronized
    private fun nextTimestampMillis(): Long {
        val next = maxOf(System.currentTimeMillis(), lastTimestampMillis + 1)
        lastTimestampMillis = next
        return next
    }

    constructor(context: Context) : this(File(context.filesDir, "agent_sessions"))

    private val sessionsDir: File
        get() = baseSessionsDir.apply { mkdirs() }

    private val legacyActiveSessionFile: File
        get() = File(sessionsDir, "active_session.json")

    private fun activeSessionsDir(): File = File(sessionsDir, "active_sessions").apply { mkdirs() }

    private fun activeSessionFile(sessionId: String): File =
        File(activeSessionsDir(), "session_$sessionId.json")

    /**
     * Records the start of an agent session, persisting initial metadata to disk.
     */
    fun recordSessionStart(
        sessionId: String,
        projectId: String,
        projectTitle: String,
        chatId: String,
        prompt: String,
        roadmap: ActiveRoadmap? = null,
        roleId: String? = null,
    ) {
        // A new run in a pinned or archived chat keeps the chat flags,
        // so pinning survives the next message in that chat.
        val prior = if (chatId.isBlank()) null else listSessionHistory()
            .firstOrNull { it.projectId == projectId && it.chatId == chatId }
        val session = PersistedAgentSession(
            sessionId = sessionId,
            projectId = projectId,
            projectTitle = projectTitle,
            chatId = chatId,
            initialPrompt = prompt,
            startedAt = nextTimestampMillis(),
            updatedAt = nextTimestampMillis(),
            status = AgentSessionStatus.RUNNING,
            activeRoadmap = roadmap,
            roleId = roleId,
            pinned = prior?.pinned ?: false,
            archived = prior?.archived ?: false,
        )
        writeActiveSession(sessionId, session)
        AppCrashLogger.checkpoint("AgentSessionStarted", "Session $sessionId in project $projectTitle")
    }

    /**
     * Updates ongoing roadmap progress and metadata for the active session.
     */
    fun updateSessionProgress(sessionId: String, roadmap: ActiveRoadmap?, summary: String? = null) {
        val current = readActiveSession(sessionId) ?: return
        val updated = current.copy(
            updatedAt = nextTimestampMillis(),
            activeRoadmap = roadmap ?: current.activeRoadmap,
            summary = summary ?: current.summary,
        )
        writeActiveSession(sessionId, updated)
    }

    /**
     * Marks session as successfully completed and archives it.
     */
    fun recordSessionCompleted(sessionId: String, summary: String? = null) {
        val current = readActiveSession(sessionId) ?: return
        val completed = current.copy(
            updatedAt = nextTimestampMillis(),
            status = AgentSessionStatus.COMPLETED,
            summary = summary,
        )
        archiveSession(completed)
        activeSessionFile(sessionId).delete()
        AppCrashLogger.checkpoint("AgentSessionCompleted", "Session ${current.sessionId}")
    }

    /**
     * Marks session as failed and archives it.
     */
    fun recordSessionFailed(sessionId: String, reason: String) {
        val current = readActiveSession(sessionId) ?: return
        val failed = current.copy(
            updatedAt = nextTimestampMillis(),
            status = AgentSessionStatus.FAILED,
            summary = reason,
        )
        archiveSession(failed)
        activeSessionFile(sessionId).delete()
        AppCrashLogger.checkpoint("AgentSessionFailed", "Session ${current.sessionId}: $reason")
    }

    /**
     * Detects if a previous session was interrupted by an app crash, force stop, or Android OOM.
     */
    fun detectInterruptedSessions(): List<PersistedAgentSession> {
        val found = mutableListOf<PersistedAgentSession>()
        val dir = activeSessionsDir()
        dir.listFiles()?.forEach { file ->
            if (!file.isFile || !file.name.startsWith("session_") || file.extension != "json") return@forEach
            val session = runCatching {
                val content = SafeFileOps.safeReadText(file) ?: return@forEach
                deserializeSession(JSONObject(content))
            }.getOrNull() ?: return@forEach
            if (session.status == AgentSessionStatus.RUNNING) {
                val marked = session.copy(status = AgentSessionStatus.INTERRUPTED)
                writeActiveSession(marked.sessionId, marked)
                AppCrashLogger.checkpoint("AgentSessionInterruptedDetected", "Detected interrupted session: ${marked.sessionId}")
                found.add(marked)
            } else if (session.status == AgentSessionStatus.INTERRUPTED) {
                found.add(session)
            }
        }
        if (legacyActiveSessionFile.exists()) {
            runCatching {
                val content = SafeFileOps.safeReadText(legacyActiveSessionFile) ?: return@runCatching
                val session = deserializeSession(JSONObject(content))
                if (session.status == AgentSessionStatus.RUNNING || session.status == AgentSessionStatus.INTERRUPTED) {
                    val marked = session.copy(status = AgentSessionStatus.INTERRUPTED)
                    writeActiveSession(marked.sessionId, marked)
                    found.add(marked)
                }
            }
            legacyActiveSessionFile.delete()
        }
        return found.sortedByDescending { it.updatedAt }
    }

    fun checkInterruptedSessions(): List<PersistedAgentSession> = detectInterruptedSessions()

    /**
     * Marks session as cancelled by user.
     */
    fun recordSessionCancelled(sessionId: String) {
        val current = readActiveSession(sessionId) ?: return
        val cancelled = current.copy(
            updatedAt = nextTimestampMillis(),
            status = AgentSessionStatus.INTERRUPTED,
            summary = "Cancelled by user",
        )
        archiveSession(cancelled)
        activeSessionFile(sessionId).delete()
        AppCrashLogger.checkpoint("AgentSessionCancelled", "Session ${current.sessionId}")
    }

    /**
     * Marks session as timed out.
     */
    fun recordSessionTimeout(sessionId: String, timeoutMs: Long) {
        val current = readActiveSession(sessionId) ?: return
        val timeoutMinutes = timeoutMs / 60_000
        val timedOut = current.copy(
            updatedAt = nextTimestampMillis(),
            status = AgentSessionStatus.FAILED,
            summary = "Session timed out after $timeoutMinutes minutes",
        )
        archiveSession(timedOut)
        activeSessionFile(sessionId).delete()
        AppCrashLogger.checkpoint("AgentSessionTimeout", "Session ${current.sessionId}")
    }

    /**
     * Clears the current active session file.
     */
    fun clearActiveSession(sessionId: String) {
        activeSessionFile(sessionId).delete()
    }

    /**
     * Lists all archived historical sessions, newest first.
     */
    fun listSessionHistory(): List<PersistedAgentSession> {
        val historyDir = File(sessionsDir, "history")
        if (!historyDir.isDirectory) return emptyList()
        val files = historyDir.listFiles() ?: return emptyList()
        val list = mutableListOf<PersistedAgentSession>()
        for (file in files) {
            if (file.isFile && file.name.startsWith("session_") && file.extension == "json") {
                val content = SafeFileOps.safeReadText(file) ?: continue
                val session = runCatching { deserializeSession(JSONObject(content)) }.getOrNull()
                if (session != null) {
                    list.add(session)
                }
            }
        }
        return list.sortedByDescending { it.updatedAt }
    }

    /** Renames a session everywhere it is stored: history and active file. */
    fun renameSession(sessionId: String, newTitle: String): Boolean {
        val title = newTitle.trim()
        if (title.isBlank()) return false
        var changed = false
        val historyFile = File(File(sessionsDir, "history"), "session_$sessionId.json")
        if (historyFile.exists()) {
            val session = runCatching {
                deserializeSession(JSONObject(SafeFileOps.safeReadText(historyFile) ?: return@runCatching null))
            }.getOrNull()
            if (session != null) {
                archiveSession(session.copy(displayTitle = title))
                changed = true
            }
        }
        readActiveSession(sessionId)?.let { active ->
            writeActiveSession(sessionId, active.copy(displayTitle = title))
            changed = true
        }
        return changed
    }

    /**
     * Sets pin/archive for a whole chat: every history and active
     * session of the same project and chat, so Recents never shows one
     * entry pinned and the next entry of the same chat unpinned. A
     * session without a chat id is updated on its own. Returns how
     * many stored records changed.
     */
    fun setChatFlags(
        sessionId: String,
        projectId: String,
        chatId: String,
        pinned: Boolean? = null,
        archived: Boolean? = null,
    ): Int {
        fun matches(session: PersistedAgentSession): Boolean =
            if (chatId.isBlank()) session.sessionId == sessionId
            else session.projectId == projectId && session.chatId == chatId
        fun updated(session: PersistedAgentSession): PersistedAgentSession = session.copy(
            pinned = pinned ?: session.pinned,
            archived = archived ?: session.archived,
        )
        var changed = 0
        listSessionHistory().filter(::matches).forEach { session ->
            archiveSession(updated(session))
            changed++
        }
        val activeDir = activeSessionsDir()
        activeDir.listFiles()?.forEach { file ->
            if (!file.isFile || !file.name.startsWith("session_") || file.extension != "json") return@forEach
            val session = runCatching {
                deserializeSession(JSONObject(SafeFileOps.safeReadText(file) ?: return@runCatching null))
            }.getOrNull() ?: return@forEach
            if (matches(session)) {
                writeActiveSession(session.sessionId, updated(session))
                changed++
            }
        }
        return changed
    }

    /** Deletes a session record from history and active storage. */
    fun deleteSession(sessionId: String): Boolean {
        val historyFile = File(File(sessionsDir, "history"), "session_$sessionId.json")
        val historyDeleted = !historyFile.exists() || historyFile.delete()
        val activeFile = activeSessionFile(sessionId)
        val activeDeleted = !activeFile.exists() || activeFile.delete()
        return historyDeleted && activeDeleted
    }

    /**
     * Prunes session history older than [retentionDays].
     */
    fun cleanupOldSessions(retentionDays: Int = 14): Int {
        val historyDir = File(sessionsDir, "history")
        if (!historyDir.isDirectory) return 0
        val cutoff = System.currentTimeMillis() - (retentionDays.toLong() * 24 * 60 * 60 * 1000L)
        var cleaned = 0
        runCatching {
            historyDir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoff) {
                    if (file.delete()) cleaned++
                }
            }
        }
        return cleaned
    }

    private fun writeActiveSession(sessionId: String, session: PersistedAgentSession) {
        runCatching {
            val json = serializeSession(session)
            SafeFileOps.atomicWriteText(activeSessionFile(sessionId), json.toString(2))
        }.onFailure {
            AppCrashLogger.log("Failed to write active session: ${it.message}")
        }
    }

    private fun readActiveSession(sessionId: String): PersistedAgentSession? {
        val file = activeSessionFile(sessionId)
        if (!file.exists()) return null
        return runCatching {
            val content = SafeFileOps.safeReadText(file) ?: return null
            val json = JSONObject(content)
            deserializeSession(json)
        }.getOrNull()
    }

    private fun archiveSession(session: PersistedAgentSession) {
        runCatching {
            val historyDir = File(sessionsDir, "history").apply { mkdirs() }
            val archiveFile = File(historyDir, "session_${session.sessionId}.json")
            val json = serializeSession(session)
            SafeFileOps.atomicWriteText(archiveFile, json.toString(2))
        }
    }

    private fun serializeSession(session: PersistedAgentSession): JSONObject {
        return JSONObject().apply {
            put("sessionId", session.sessionId)
            put("projectId", session.projectId)
            put("projectTitle", session.projectTitle)
            put("chatId", session.chatId)
            put("initialPrompt", session.initialPrompt)
            put("startedAt", session.startedAt)
            put("updatedAt", session.updatedAt)
            put("status", session.status.name)
            put("summary", session.summary)
            put("roleId", session.roleId)
            put("displayTitle", session.displayTitle)
            put("pinned", session.pinned)
            put("archived", session.archived)
            session.activeRoadmap?.let { rm ->
                put("roadmap", JSONObject().apply {
                    put("id", rm.id)
                    put("title", rm.title)
                    put("steps", JSONArray().apply {
                        rm.steps.forEach { s ->
                            put(JSONObject().apply {
                                put("id", s.id)
                                put("title", s.title)
                                put("description", s.description)
                                put("status", s.status.name)
                                put("files", JSONArray(s.filesAffected))
                            })
                        }
                    })
                })
            }
        }
    }

    private fun deserializeSession(json: JSONObject): PersistedAgentSession {
        val roadmapJson = json.optJSONObject("roadmap")
        val roadmap = roadmapJson?.let { rm ->
            val stepsArr = rm.optJSONArray("steps") ?: JSONArray()
            val steps = mutableListOf<RoadmapStep>()
            for (i in 0 until stepsArr.length()) {
                val sObj = stepsArr.getJSONObject(i)
                val filesArr = sObj.optJSONArray("files") ?: JSONArray()
                val files = (0 until filesArr.length()).map { filesArr.getString(it) }
                val statusStr = sObj.optString("status", StepStatus.PENDING.name)
                val status = runCatching { StepStatus.valueOf(statusStr) }.getOrDefault(StepStatus.PENDING)
                steps.add(
                    RoadmapStep(
                        id = sObj.getString("id"),
                        title = sObj.getString("title"),
                        description = sObj.optString("description", ""),
                        status = status,
                        filesAffected = files,
                    )
                )
            }
            ActiveRoadmap(
                id = rm.getString("id"),
                title = rm.getString("title"),
                summary = rm.optString("summary", ""),
                steps = steps,
            )
        }

        val statusStr = json.optString("status", AgentSessionStatus.RUNNING.name)
        val status = runCatching { AgentSessionStatus.valueOf(statusStr) }.getOrDefault(AgentSessionStatus.RUNNING)

        return PersistedAgentSession(
            sessionId = json.getString("sessionId"),
            projectId = json.getString("projectId"),
            projectTitle = json.optString("projectTitle", "Project"),
            chatId = json.optString("chatId", ""),
            initialPrompt = json.optString("initialPrompt", ""),
            startedAt = json.optLong("startedAt", System.currentTimeMillis()),
            updatedAt = json.optLong("updatedAt", System.currentTimeMillis()),
            status = status,
            activeRoadmap = roadmap,
            summary = json.optString("summary").takeIf { it.isNotBlank() },
            roleId = json.optString("roleId").takeIf { it.isNotBlank() },
            displayTitle = json.optString("displayTitle").takeIf { it.isNotBlank() },
            pinned = json.optBoolean("pinned", false),
            archived = json.optBoolean("archived", false),
        )
    }
}
