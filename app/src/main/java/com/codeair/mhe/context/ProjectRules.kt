package com.codeair.mhe.context

import java.io.File
import java.nio.file.Files

/**
 * Project rules files auto-read into agent context.
 *
 * Covers the common conventions agents already honour elsewhere:
 * AGENTS.md, CLAUDE.md, GEMINI.md, .cursorrules, cursor rules folder,
 * .windsurfrules, .github/muse-instructions.md, CONVENTIONS.md and
 * nested AGENTS.md / CLAUDE.md in subdirectories.
 *
 * Safety: only those named files are read, symlinks escaping the workspace
 * are skipped, binary/oversized files are skipped, identical contents are
 * de-duplicated, and the rendered block is trimmed to a token budget with
 * an honest truncation note. Nothing here is invented: no file, no block.
 */
data class ProjectRuleFile(
    val relativePath: String,
    val content: String,
)

object ProjectRules {

    /** Root-level rules files, in priority order (first wins budget). */
    val ROOT_RULE_FILES: List<String> = listOf(
        "AGENTS.md",
        "CLAUDE.md",
        "GEMINI.md",
        ".cursorrules",
        ".windsurfrules",
        ".github/muse-instructions.md",
        "CONVENTIONS.md",
        ".rules",
    )

    private val NESTED_RULE_NAMES = setOf("AGENTS.md", "CLAUDE.md")
    private val CURSOR_RULES_DIR = ".cursor/rules"
    private val SKIP_DIRS = setOf(
        ".git", "node_modules", "build", "dist", "target", ".gradle",
        ".idea", ".next", ".dart_tool", ".venv", "venv", ".claude",
    )

    const val MAX_RULE_FILE_BYTES: Long = 64_000
    const val MAX_RULE_FILES: Int = 12
    const val MAX_NESTED_DEPTH: Int = 4

    /** Discovers rules files under [workspace], priority order, de-duplicated. */
    fun discover(workspace: File): List<ProjectRuleFile> {
        val root = runCatching { workspace.canonicalFile }.getOrNull() ?: return emptyList()
        if (!root.isDirectory) return emptyList()
        val found = mutableListOf<ProjectRuleFile>()
        val seenPaths = mutableSetOf<String>()
        val seenContent = mutableSetOf<Int>()

        fun add(file: File) {
            if (found.size >= MAX_RULE_FILES) return
            val relative = runCatching {
                file.canonicalFile.relativeTo(root).invariantSeparatorsPath
            }.getOrNull() ?: return
            if (relative in seenPaths) return
            val content = readRulesFile(root, file) ?: return
            if (!seenContent.add(content.hashCode())) return
            seenPaths += relative
            found += ProjectRuleFile(relative, content)
        }

        ROOT_RULE_FILES.forEach { add(File(root, it)) }

        // Cursor rules folder markdown files, name order for determinism.
        File(root, CURSOR_RULES_DIR).takeIf { it.isDirectory }
            ?.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".md") || it.name.endsWith(".mdc")) }
            ?.sortedBy { it.name.lowercase() }
            ?.forEach(::add)

        // Nested AGENTS.md / CLAUDE.md (monorepo packages), shallow first.
        val nested = mutableListOf<File>()
        root.walkTopDown()
            .maxDepth(MAX_NESTED_DEPTH)
            .onEnter { dir ->
                dir == root || (dir.name !in SKIP_DIRS && !Files.isSymbolicLink(dir.toPath()))
            }
            .filter { it.isFile && it.name in NESTED_RULE_NAMES && it.parentFile != root }
            .forEach { nested += it }
        nested
            .sortedWith(compareBy({ it.relativeTo(root).invariantSeparatorsPath.count { c -> c == '/' } },
                { it.relativeTo(root).invariantSeparatorsPath.lowercase() }))
            .forEach(::add)

        return found
    }

    private fun readRulesFile(root: File, file: File): String? {
        if (!file.isFile || Files.isSymbolicLink(file.toPath())) return null
        if (file.length() <= 0 || file.length() > MAX_RULE_FILE_BYTES) return null
        val canonical = runCatching { file.canonicalFile }.getOrNull() ?: return null
        if (!canonical.toPath().startsWith(root.toPath())) return null
        val text = runCatching { canonical.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        if (text.any { it == '\u0000' }) return null
        return text.trim().takeIf { it.isNotBlank() }
    }

    /**
     * Renders [rules] as one context block within [tokenBudget] tokens
     * (measured with [tokenizer]). Files keep priority order; a file that
     * does not fit whole is truncated with a marker, later files are named
     * as omitted instead of silently dropped.
     */
    fun render(
        rules: List<ProjectRuleFile>,
        tokenBudget: Int,
        tokenizer: ModelTokenizer = ApproximateTokenizer(),
    ): String {
        if (rules.isEmpty() || tokenBudget <= 0) return ""
        val header = "<project_rules>\n" +
            "Project rules files found in this workspace. Follow them unless the user says otherwise.\n"
        val footer = "\n</project_rules>"
        var remaining = tokenBudget - tokenizer.countTokens(header + footer)
        if (remaining <= 0) return ""

        val body = StringBuilder()
        val omitted = mutableListOf<String>()
        for (rule in rules) {
            val label = "\n--- ${rule.relativePath} ---\n"
            val labelTokens = tokenizer.countTokens(label)
            if (remaining <= labelTokens + MIN_RULE_TOKENS) {
                omitted += rule.relativePath
                continue
            }
            val available = remaining - labelTokens
            val contentTokens = tokenizer.countTokens(rule.content)
            if (contentTokens <= available) {
                body.append(label).append(rule.content)
                remaining -= labelTokens + contentTokens
            } else {
                // Approximate char budget from the token budget; re-measure
                // and shrink until the block truly fits.
                var chars = (available * CHARS_PER_TOKEN).coerceAtMost(rule.content.length)
                var piece = rule.content.take(chars).trimEnd() + TRUNCATION_MARKER
                while (tokenizer.countTokens(piece) > available && chars > 0) {
                    chars = (chars * 3 / 4).coerceAtLeast(0)
                    piece = rule.content.take(chars).trimEnd() + TRUNCATION_MARKER
                }
                if (chars <= 0) {
                    omitted += rule.relativePath
                    continue
                }
                body.append(label).append(piece)
                remaining -= labelTokens + tokenizer.countTokens(piece)
            }
        }
        if (body.isEmpty()) return ""
        if (omitted.isNotEmpty()) {
            val note = "\n[Omitted for token budget: ${omitted.joinToString(", ")}]"
            if (tokenizer.countTokens(note) <= remaining) body.append(note)
        }
        return header + body.toString().trim() + footer
    }

    /** Convenience: discover + render in one call. */
    fun contextBlock(
        workspace: File,
        tokenBudget: Int,
        tokenizer: ModelTokenizer = ApproximateTokenizer(),
    ): String = render(discover(workspace), tokenBudget, tokenizer)

    private const val MIN_RULE_TOKENS = 16
    private const val CHARS_PER_TOKEN = 4
    private const val TRUNCATION_MARKER = "\n[Truncated for token budget]"
}
