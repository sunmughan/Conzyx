package com.codeair.mhe.context

import com.codeair.mhe.runtime.IndexedFile

/**
 * Repo map: a compact, token-budgeted map of the project (paths, languages
 * and top symbols from the real project index) so the agent starts oriented
 * instead of listing directories. Ranking prefers mentioned files, entry
 * points, recently changed files and symbol-rich files; whatever does not
 * fit the budget is counted as omitted, never silently dropped.
 */
object RepoMap {

    const val DEFAULT_TOKEN_BUDGET: Int = 800
    private const val MAX_SYMBOLS_PER_FILE: Int = 6

    private val ENTRY_POINT_NAMES = setOf(
        "main.kt", "main.java", "main.py", "main.ts", "main.js", "main.tsx",
        "index.ts", "index.js", "index.tsx", "index.html", "app.kt", "app.py",
        "app.ts", "app.tsx", "app.js", "manage.py", "server.py", "server.ts",
        "build.gradle.kts", "build.gradle", "settings.gradle.kts",
        "package.json", "pyproject.toml", "cargo.toml", "go.mod", "pom.xml",
        "readme.md", "agents.md", "claude.md",
    )

    data class RepoMapResult(
        val text: String,
        val tokensUsed: Int,
        val filesShown: Int,
        val filesOmitted: Int,
    )

    fun build(
        files: List<IndexedFile>,
        tokenBudget: Int = DEFAULT_TOKEN_BUDGET,
        mentionedPaths: List<String> = emptyList(),
        tokenizer: ModelTokenizer = ApproximateTokenizer(),
    ): RepoMapResult {
        if (files.isEmpty() || tokenBudget <= 0) {
            return RepoMapResult("", 0, 0, files.size)
        }
        val mentioned = mentionedPaths.map { it.replace('\\', '/').trim('/') }.toSet()
        val newest = files.maxOfOrNull { it.lastModified } ?: 0L
        val ranked = files.sortedWith(
            compareByDescending<IndexedFile> { score(it, mentioned, newest) }
                .thenBy { it.path.lowercase() }
        )

        val header = "<repo_map files=\"${files.size}\">"
        val footer = "</repo_map>"
        var remaining = tokenBudget - tokenizer.countTokens(header + footer) - 8
        if (remaining <= 0) return RepoMapResult("", 0, 0, files.size)

        val lines = mutableListOf<String>()
        var shown = 0
        for (file in ranked) {
            val line = renderLine(file)
            val cost = tokenizer.countTokens(line) + 1
            if (cost > remaining) continue
            lines += line
            remaining -= cost
            shown++
        }
        if (shown == 0) return RepoMapResult("", 0, 0, files.size)

        val omitted = files.size - shown
        val body = StringBuilder()
        // Group by top directory so the map reads like a tree, keeping the
        // ranked order inside each group.
        val grouped = lines.groupBy { it.substringBefore('/', missingDelimiterValue = ".") }
        for ((dir, dirLines) in grouped) {
            if (dir != ".") body.appendLine("$dir/")
            // Full paths stay intact so the agent can copy them verbatim.
            dirLines.forEach { body.appendLine(if (dir == ".") it else "  $it") }
        }
        if (omitted > 0) body.appendLine("[+$omitted more files not shown]")
        val text = header + "\n" + body.toString().trimEnd() + "\n" + footer
        // Grouping adds directory lines the per-line budget did not count;
        // trim trailing file lines until the measured block fits.
        var result = text
        while (tokenizer.countTokens(result) > tokenBudget && shown > 1) {
            val resultLines = result.lines().toMutableList()
            val lastFileLine = resultLines.indexOfLast {
                it.isNotBlank() && !it.startsWith("<") && !it.startsWith("[+") && !it.endsWith("/")
            }
            if (lastFileLine < 0) break
            resultLines.removeAt(lastFileLine)
            shown--
            result = resultLines.joinToString("\n")
                .replace(Regex("""\[\+\d+ more files not shown]"""), "[+${files.size - shown} more files not shown]")
        }
        return RepoMapResult(
            text = result,
            tokensUsed = tokenizer.countTokens(result),
            filesShown = shown,
            filesOmitted = files.size - shown,
        )
    }

    private fun renderLine(file: IndexedFile): String {
        val symbols = file.symbols
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_SYMBOLS_PER_FILE)
        val symbolText = if (symbols.isEmpty()) "" else " : ${symbols.joinToString(", ")}"
        val language = file.language.takeIf { it.isNotBlank() }?.let { " [$it]" } ?: ""
        return "${file.path}$language$symbolText"
    }

    private fun score(file: IndexedFile, mentioned: Set<String>, newest: Long): Int {
        var score = 0
        val path = file.path.replace('\\', '/')
        if (path in mentioned || mentioned.any { path.startsWith("$it/") }) score += 100
        if (path.substringAfterLast('/').lowercase() in ENTRY_POINT_NAMES) score += 40
        // Shallower files orient faster than deep leaves.
        score += (12 - path.count { it == '/' } * 3).coerceAtLeast(0)
        score += file.symbols.size.coerceAtMost(20)
        // Recently touched files are usually the live part of the repo.
        if (newest > 0 && file.lastModified > 0) {
            val ageDays = (newest - file.lastModified) / 86_400_000L
            score += when {
                ageDays <= 1 -> 15
                ageDays <= 7 -> 10
                ageDays <= 30 -> 5
                else -> 0
            }
        }
        return score
    }
}
