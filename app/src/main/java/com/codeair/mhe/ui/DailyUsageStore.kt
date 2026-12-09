package com.codeair.mhe.ui

import android.content.Context
import java.time.Instant
import java.time.ZoneId

/**
 * Real per-day time-in-app tracking for the drawer "Daily hours" badge.
 * Foreground time accumulates into a per-day SharedPreferences total; the
 * badge reads that total, never a hardcoded value. A fresh install starts
 * at "0 min" and grows as the app is actually used.
 *
 * shortcut: a foreground session crossing midnight counts to the day it
 * ends; split it across days if day-boundary accuracy ever matters.
 */
class DailyUsageStore(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences("daily_usage", Context.MODE_PRIVATE)
    }

    @Volatile
    private var foregroundSinceMillis: Long? = null

    fun onForeground(nowMillis: Long = System.currentTimeMillis()) {
        if (foregroundSinceMillis == null) foregroundSinceMillis = nowMillis
    }

    fun onBackground(nowMillis: Long = System.currentTimeMillis()) {
        val since = foregroundSinceMillis ?: return
        foregroundSinceMillis = null
        val elapsed = (nowMillis - since).coerceAtLeast(0L)
        if (elapsed > 0) addMillis(elapsed, nowMillis)
    }

    fun todayMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        prefs.getLong(dayKey(nowMillis), 0L)

    /** Stored total plus the current foreground session, for a live badge. */
    fun todayMillisIncludingSession(nowMillis: Long = System.currentTimeMillis()): Long =
        todayMillis(nowMillis) + sessionMillis(foregroundSinceMillis, nowMillis)

    internal fun addMillis(millis: Long, nowMillis: Long = System.currentTimeMillis()) {
        val key = dayKey(nowMillis)
        prefs.edit().putLong(key, prefs.getLong(key, 0L) + millis).apply()
    }

    companion object {
        internal fun dayKey(nowMillis: Long): String =
            Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate().toString()

        /** Pure session math, kept testable without Android prefs. */
        internal fun sessionMillis(foregroundSinceMillis: Long?, nowMillis: Long): Long =
            foregroundSinceMillis?.let { (nowMillis - it).coerceAtLeast(0L) } ?: 0L
    }
}
