package com.codeair.mhe.ui

/**
 * Chat follow rule: auto-scroll only while the user is at the bottom.
 * Scrolling up to read pauses it; returning to the bottom resumes it.
 */
internal fun shouldAutoScrollChat(
    userScrolledUp: Boolean,
    canScrollForward: Boolean,
    isScrollInProgress: Boolean,
): Boolean = !userScrolledUp && !canScrollForward && !isScrollInProgress
