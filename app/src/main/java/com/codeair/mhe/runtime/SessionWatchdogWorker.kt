package com.codeair.mhe.runtime

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.codeair.mhe.AppCrashLogger
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.session.AgentSessionManager
import org.json.JSONArray
import java.io.File
import java.util.Calendar

/**
 * Phase 5: background watchdog for agent sessions.
 *
 * Runs every 15 minutes via WorkManager (the only periodic background
 * mechanism that survives app kill and Doze). It marks sessions that died
 * with the process as INTERRUPTED and reminds the user when interrupted
 * sessions or queued prompts are waiting to resume. It never starts an
 * agent run itself: resuming stays a foreground, user-confirmed action.
 * A failure in one cycle is logged and skipped; the next 15-minute tick
 * tries again instead of retrying in a loop.
 */
class SessionWatchdogWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val interrupted = AgentSessionManager(applicationContext).detectInterruptedSessions().size
            val queued = countQueuedPrompts(File(applicationContext.filesDir, "chats"))
            if (shouldRemind(interrupted, queued)) {
                NotificationCoordinator.postResumeReminder(applicationContext, interrupted, queued)
            }
            // Evening trick-streak nudge: at most once a day, only when no
            // trick ran today and the toggle is on. The run-days file is
            // the same one TricksStore reads (tricks_preferences /
            // trick_run_days_json); the worker reads it directly because
            // TricksStore lives in the ui package.
            val prefs = AppPreferences(applicationContext)
            val today = System.currentTimeMillis() / 86_400_000L
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (shouldSendStreakReminder(
                    hourOfDay = hour,
                    ranTrickToday = today in loadTrickRunDays(applicationContext),
                    remindedToday = prefs.lastTrickStreakReminderDay == today,
                    enabled = prefs.notificationTrickStreakReminderEnabled,
                )
            ) {
                NotificationCoordinator.postTrickStreakReminder(applicationContext)
                prefs.lastTrickStreakReminderDay = today
            }
            Result.success()
        } catch (e: Exception) {
            AppCrashLogger.checkpoint("SessionWatchdogFailed", e.message ?: e.toString())
            Result.success()
        }
    }
}

/** Evening window for the trick-streak nudge: 6pm up to 10pm. */
fun shouldSendStreakReminder(
    hourOfDay: Int,
    ranTrickToday: Boolean,
    remindedToday: Boolean,
    enabled: Boolean,
): Boolean = enabled && !ranTrickToday && !remindedToday && hourOfDay in 18..21

private fun loadTrickRunDays(context: Context): Set<Long> {
    val raw = context.getSharedPreferences("tricks_preferences", Context.MODE_PRIVATE)
        .getString("trick_run_days_json", null) ?: return emptySet()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i -> arr.getLong(i) }.toSet()
    }.getOrDefault(emptySet())
}

/** True when interrupted sessions or queued prompts are waiting to resume. */
fun shouldRemind(interruptedCount: Int, queuedPromptCount: Int): Boolean =
    interruptedCount > 0 || queuedPromptCount > 0

/**
 * Counts queued prompts under [chatsDir] (filesDir/chats/<projectId>/<chatId>.queued.json).
 * Reads the arrays, not the files: a drained queue still leaves an empty
 * `[]` file behind, and mid-write `.tmp` files are ignored.
 */
fun countQueuedPrompts(chatsDir: File): Int {
    if (!chatsDir.isDirectory) return 0
    var total = 0
    chatsDir.walkTopDown().forEach { file ->
        if (file.isFile && file.name.endsWith(".queued.json")) {
            total += runCatching { JSONArray(file.readText()).length() }.getOrDefault(0)
        }
    }
    return total
}
