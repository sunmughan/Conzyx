package com.codeair.mhe.mcp

/**
 * §8.12: tool names that change something (create, merge, write, run a
 * shell command, …). The "Off by default, needs your confirm tap" note in
 * the tools list is shown only for these, where the confirm gate really
 * applies; read-only tools (list, get, search, …) run without it.
 */
fun isMutatingMcpToolName(name: String): Boolean {
    val lower = name.lowercase()
    val verb = lower.substringBefore('_').substringBefore('-')
    return verb in setOf(
        "create", "merge", "update", "delete", "write", "set", "add",
        "remove", "publish", "run", "insert", "drop", "alter", "commit",
        "push", "close", "reopen", "approve", "execute", "call",
    ) || lower.startsWith("run_command")
}
