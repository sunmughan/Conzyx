package com.codeair.mhe.ui

/**
 * Chat screen only. Some models emit raw tool call markup as plain
 * assistant text instead of a real tool call. That markup must never
 * render in the chat bubble (31 Dec 2026 screenshot showed a raw
 * tool_call block with a pwd command). Strip every known raw form,
 * including an unfinished block still streaming in. If nothing clean
 * remains, show one clean Thinking line.
 */
internal fun cleanAssistantChatText(text: String): String {
    var clean = text
    val blockTags = listOf(
        "tool_call", "tool_calls", "function_calls", "function_call",
        "invoke", "antml:function_calls", "antml:invoke",
    )
    for (tag in blockTags) {
        clean = clean.replace(
            Regex("(?is)<$tag\\b[^>]*>.*?</$tag\\s*>"),
            "",
        )
    }
    // function and parameter forms carry the tool name in the tag.
    clean = clean.replace(
        Regex("(?is)<function\\s*=\\s*[^>]+>.*?</function\\s*>"),
        "",
    )
    clean = clean.replace(
        Regex("(?is)<parameter\\s*=\\s*[^>]+>.*?</parameter\\s*>"),
        "",
    )
    // Unfinished block still streaming: cut from its opening tag.
    val tailStart = listOf(
        "<tool_call", "<tool_calls", "<function_calls", "<function_call",
        "<function=", "<function =", "<parameter=", "<parameter =",
        "<invoke", "<antml:",
    ).map { clean.indexOf(it, ignoreCase = true) }
        .filter { it >= 0 }
        .minOrNull()
    if (tailStart != null) {
        clean = clean.substring(0, tailStart)
    }
    clean = clean.replace(Regex("\\n{3,}"), "\n\n").trim()
    return clean.ifBlank { "Thinking" }
}
