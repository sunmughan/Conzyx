package com.codeair.mhe.ui

/** Show What's New once after an update, never on a fresh install. */
internal fun shouldShowWhatsNew(lastSeenVersionCode: Int, currentVersionCode: Int): Boolean =
    lastSeenVersionCode in 1 until currentVersionCode

internal val WHATS_NEW_NOTES: List<String> = listOf(
    "Agent par click karte hi sirf Agent setup khulta hai",
    "Backup & Restore: projects, chats aur settings ek file me, password ke saath encrypted",
    "Hindi language Settings me",
    "Terminal Stop, chat auto-scroll pause, connection test aur skip setup",
    "Custom headers, WebSearch, files me syntax aur Git commit/push",
)
