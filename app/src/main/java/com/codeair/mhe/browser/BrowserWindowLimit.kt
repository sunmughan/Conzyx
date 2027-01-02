package com.codeair.mhe.browser

import android.app.ActivityManager
import android.content.Context

/**
 * How many real browser windows (one retained WebView each) this device
 * may hold at once. The number is always fetched automatically from
 * [ActivityManager] at the moment a new window is requested; there is no
 * user setting and no manual selection anywhere.
 *
 * Total RAM sets the ceiling, currently available RAM can only lower it,
 * and a low-RAM device is capped at two windows. Unknown totals (probe
 * failure) fall back to two windows rather than guessing high.
 */
fun maxBrowserWindows(totalRamBytes: Long, availRamBytes: Long, lowRamDevice: Boolean): Int {
    val gib = 1024L * 1024L * 1024L
    var limit = when {
        totalRamBytes <= 0L -> 2
        totalRamBytes >= 12 * gib -> 8
        totalRamBytes >= 8 * gib -> 6
        totalRamBytes >= 6 * gib -> 5
        totalRamBytes >= 4 * gib -> 4
        totalRamBytes >= 3 * gib -> 3
        totalRamBytes >= 2 * gib -> 2
        else -> 1
    }
    if (availRamBytes > 0L) {
        val availCap = when {
            availRamBytes < 384L * 1024L * 1024L -> 1
            availRamBytes < 768L * 1024L * 1024L -> 2
            availRamBytes < 1536L * 1024L * 1024L -> 3
            availRamBytes < 3 * gib -> 5
            else -> Int.MAX_VALUE
        }
        limit = minOf(limit, availCap)
    }
    if (lowRamDevice) limit = minOf(limit, 2)
    return limit.coerceIn(1, 8)
}

fun canOpenBrowserWindow(currentWindows: Int, maxWindows: Int): Boolean =
    currentWindows < maxWindows

/** Live ActivityManager probe. Called fresh for every new-window request. */
object BrowserRamProbe {
    fun maxWindows(context: Context): Int {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return maxBrowserWindows(0L, 0L, false)
        val info = ActivityManager.MemoryInfo()
        runCatching { manager.getMemoryInfo(info) }
        return maxBrowserWindows(
            totalRamBytes = info.totalMem,
            availRamBytes = info.availMem,
            lowRamDevice = runCatching { manager.isLowRamDevice }.getOrDefault(false),
        )
    }
}
