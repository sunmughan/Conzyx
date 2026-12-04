package com.codeair.mhe.editor

enum class FoldType {
    BRACES,
    INDENTATION,
    IMPORT_BLOCK,
    COMMENT_BLOCK,
}

data class FoldableRange(
    val startLine: Int, // 1-indexed
    val endLine: Int,   // 1-indexed
    val type: FoldType,
    val previewText: String = "...",
)

data class FoldedLineDisplay(
    val originalLineNumber: Int,
    val text: String,
    val isFoldedHeader: Boolean = false,
    val isFoldableStart: Boolean = false,
    val matchingRange: FoldableRange? = null,
)

/**
 * Engine responsible for detecting collapsible code regions and computing
 * folded text transformations for the mobile code editor.
 */
object CodeFoldingEngine {

    /**
     * Finds all collapsible code ranges in the provided document content.
     */
    fun findFoldableRanges(text: String, language: String = "Kotlin"): List<FoldableRange> {
        val lines = text.lines()
        if (lines.size <= 2) return emptyList()

        val ranges = mutableListOf<FoldableRange>()

        // 1. Multi-line comment folding (/* ... */ or """ ... """)
        ranges.addAll(findCommentBlockFolds(lines))

        // 2. Import block folding (3 or more consecutive import lines)
        ranges.addAll(findImportBlockFolds(lines))

        // 3. Language-specific folding
        if (language.equals("Python", ignoreCase = true) || language.equals("YAML", ignoreCase = true)) {
            ranges.addAll(findIndentationFolds(lines))
        } else {
            ranges.addAll(findBraceFolds(lines))
        }

        return ranges.distinctBy { "${it.startLine}:${it.endLine}" }.sortedBy { it.startLine }
    }

    private fun findBraceFolds(lines: List<String>): List<FoldableRange> {
        val folds = mutableListOf<FoldableRange>()
        val stack = ArrayDeque<Int>() // stores 1-indexed line numbers where '{' opened

        for (i in lines.indices) {
            val lineNum = i + 1
            val line = lines[i]

            // Simple scanner ignoring characters inside single-line strings
            var inString = false
            var escape = false

            for (ch in line) {
                if (escape) {
                    escape = false
                    continue
                }
                if (ch == '\\') {
                    escape = true
                    continue
                }
                if (ch == '"' || ch == '\'') {
                    inString = !inString
                    continue
                }
                if (!inString) {
                    if (ch == '{') {
                        stack.addLast(lineNum)
                    } else if (ch == '}') {
                        if (stack.isNotEmpty()) {
                            val startLine = stack.removeLast()
                            if (lineNum > startLine) {
                                folds.add(
                                    FoldableRange(
                                        startLine = startLine,
                                        endLine = lineNum,
                                        type = FoldType.BRACES,
                                        previewText = "{ ... }",
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        return folds
    }

    private fun findIndentationFolds(lines: List<String>): List<FoldableRange> {
        val folds = mutableListOf<FoldableRange>()
        val indentStack = ArrayDeque<Pair<Int, Int>>() // (lineNum, indentLevel)

        for (i in lines.indices) {
            val lineNum = i + 1
            val line = lines[i]
            if (line.isBlank() || line.trimStart().startsWith("#")) continue

            val indent = line.takeWhile { it == ' ' || it == '\t' }.length

            while (indentStack.isNotEmpty() && indent <= indentStack.last().second) {
                val (startLine, _) = indentStack.removeLast()
                val prevContentLine = (i downTo 1).firstOrNull { lines[it - 1].isNotBlank() } ?: (lineNum - 1)
                if (prevContentLine > startLine) {
                    folds.add(
                        FoldableRange(
                            startLine = startLine,
                            endLine = prevContentLine,
                            type = FoldType.INDENTATION,
                            previewText = ": ...",
                        )
                    )
                }
            }

            if (line.trimEnd().endsWith(":")) {
                indentStack.addLast(lineNum to indent)
            }
        }

        while (indentStack.isNotEmpty()) {
            val (startLine, _) = indentStack.removeLast()
            val lastLine = lines.size
            if (lastLine > startLine) {
                folds.add(
                    FoldableRange(
                        startLine = startLine,
                        endLine = lastLine,
                        type = FoldType.INDENTATION,
                        previewText = ": ...",
                    )
                )
            }
        }

        return folds
    }

    private fun findImportBlockFolds(lines: List<String>): List<FoldableRange> {
        val folds = mutableListOf<FoldableRange>()
        var importStart: Int? = null
        var lastImportLine: Int? = null

        for (i in lines.indices) {
            val lineNum = i + 1
            val trimmed = lines[i].trim()

            if (trimmed.startsWith("import ") || (trimmed.startsWith("from ") && trimmed.contains(" import "))) {
                if (importStart == null) importStart = lineNum
                lastImportLine = lineNum
            } else if (trimmed.isNotBlank()) {
                if (importStart != null && lastImportLine != null && (lastImportLine - importStart >= 2)) {
                    folds.add(
                        FoldableRange(
                            startLine = importStart,
                            endLine = lastImportLine,
                            type = FoldType.IMPORT_BLOCK,
                            previewText = "imports ...",
                        )
                    )
                }
                importStart = null
                lastImportLine = null
            }
        }

        if (importStart != null && lastImportLine != null && (lastImportLine - importStart >= 2)) {
            folds.add(
                FoldableRange(
                    startLine = importStart,
                    endLine = lastImportLine,
                    type = FoldType.IMPORT_BLOCK,
                    previewText = "imports ...",
                )
            )
        }

        return folds
    }

    private fun findCommentBlockFolds(lines: List<String>): List<FoldableRange> {
        val folds = mutableListOf<FoldableRange>()
        var commentStart: Int? = null

        for (i in lines.indices) {
            val lineNum = i + 1
            val line = lines[i]

            if (commentStart == null) {
                if (line.contains("/*") && !line.contains("*/")) {
                    commentStart = lineNum
                } else if (line.trim().startsWith("\"\"\"") && line.trim().count { it == '"' } <= 3) {
                    commentStart = lineNum
                }
            } else {
                if (line.contains("*/") || (line.contains("\"\"\""))) {
                    folds.add(
                        FoldableRange(
                            startLine = commentStart,
                            endLine = lineNum,
                            type = FoldType.COMMENT_BLOCK,
                            previewText = "/* ... */",
                        )
                    )
                    commentStart = null
                }
            }
        }
        return folds
    }

    /**
     * Determines whether a specific line falls within any currently active (collapsed) folded range.
     * Returns true if line is collapsed and should be hidden.
     */
    fun isLineHiddenByFold(lineNumber: Int, activeFolds: Set<FoldableRange>): Boolean {
        return activeFolds.any { range -> lineNumber > range.startLine && lineNumber <= range.endLine }
    }

    /**
     * Collapses [activeFolds] out of [text] for display: the first line of
     * each folded range stays, the lines after it up to the range end are
     * removed, and one "… N lines folded" marker line takes their place.
     * The underlying buffer text is untouched — this only builds the visible
     * text plus the offset maps the editor's VisualTransformation needs to
     * keep cursor/selection in original coordinates.
     */
    fun foldText(text: String, activeFolds: Set<FoldableRange>): FoldedText {
        val lines = text.split('\n')
        if (activeFolds.isEmpty()) {
            return FoldedText(
                visibleText = text,
                lines = lines.mapIndexed { index, line -> FoldedLine(index + 1, line) },
                keptSpans = listOf(KeptSpan(0, text.length, 0)),
                markerSpans = emptyList(),
                originalLength = text.length,
            )
        }
        // Char offset of each line start.
        val starts = IntArray(lines.size)
        var offset = 0
        for (i in lines.indices) {
            starts[i] = offset
            offset += lines[i].length + 1
        }
        val hidden = BooleanArray(lines.size)
        for (range in activeFolds) {
            for (lineNumber in (range.startLine + 1)..range.endLine) {
                if (lineNumber in 1..lines.size) hidden[lineNumber - 1] = true
            }
        }
        val visibleLines = mutableListOf<FoldedLine>()
        val keptSpans = mutableListOf<KeptSpan>()
        val markerSpans = mutableListOf<MarkerSpan>()
        val builder = StringBuilder()
        var visibleLength = 0
        var i = 0
        while (i < lines.size) {
            if (hidden[i]) {
                i++
                continue
            }
            // Keep this line verbatim, including its newline (except the
            // last line, which has none). Adjacent kept lines merge into
            // one span so the offset maps stay short.
            val lineStart = starts[i]
            val hasNewline = i < lines.size - 1
            val chunkLength = lines[i].length + if (hasNewline) 1 else 0
            val previous = keptSpans.lastOrNull()
            if (previous != null && previous.originalEnd == lineStart) {
                keptSpans[keptSpans.lastIndex] = previous.copy(originalEnd = lineStart + chunkLength)
            } else {
                keptSpans.add(KeptSpan(lineStart, lineStart + chunkLength, visibleLength))
            }
            builder.append(lines[i])
            if (hasNewline) builder.append('\n')
            visibleLength += chunkLength
            visibleLines.add(FoldedLine(i + 1, lines[i]))
            // One marker line for the hidden run directly after this line.
            var run = 0
            var j = i + 1
            while (j < lines.size && hidden[j]) {
                run++
                j++
            }
            if (run > 0) {
                val markerText = if (run == 1) "… 1 line folded" else "… $run lines folded"
                val hasMore = j < lines.size
                markerSpans.add(
                    MarkerSpan(
                        visibleStart = visibleLength,
                        visibleEnd = visibleLength + markerText.length + if (hasMore) 1 else 0,
                        originalAnchor = starts[i + 1],
                    )
                )
                builder.append(markerText)
                if (hasMore) builder.append('\n')
                visibleLength += markerText.length + if (hasMore) 1 else 0
                visibleLines.add(FoldedLine(null, markerText, isMarker = true))
                i = j
            } else {
                i++
            }
        }
        return FoldedText(
            visibleText = builder.toString(),
            lines = visibleLines,
            keptSpans = keptSpans,
            markerSpans = markerSpans,
            originalLength = text.length,
        )
    }
}

/** One visible line after folding: a kept source line, or a fold marker. */
data class FoldedLine(
    /** 1-based source line, null for a marker line. */
    val originalLineNumber: Int?,
    val text: String,
    val isMarker: Boolean = false,
)

/** A char span of the original text kept verbatim in the folded view. */
data class KeptSpan(val originalStart: Int, val originalEnd: Int, val visibleStart: Int)

/** A marker line inserted in the folded view; it maps back to the first hidden char. */
data class MarkerSpan(val visibleStart: Int, val visibleEnd: Int, val originalAnchor: Int)

/**
 * The folded view of a buffer: visible text plus the maps between original
 * and visible offsets. Offsets inside a hidden region map to the marker
 * line (original -> visible) and to the first hidden char (visible -> original).
 */
data class FoldedText(
    val visibleText: String,
    val lines: List<FoldedLine>,
    val keptSpans: List<KeptSpan>,
    val markerSpans: List<MarkerSpan>,
    val originalLength: Int,
) {
    fun originalToVisible(offset: Int): Int {
        val o = offset.coerceIn(0, originalLength)
        for (span in keptSpans) {
            if (o <= span.originalEnd) {
                return (span.visibleStart + (o - span.originalStart))
                    .coerceIn(span.visibleStart, span.visibleStart + (span.originalEnd - span.originalStart))
            }
            // o is in the hidden gap before the next kept span: the marker
            // line just before that span.
            val nextSpan = keptSpans.getOrNull(keptSpans.indexOf(span) + 1) ?: break
            if (o < nextSpan.originalStart) {
                return markerSpans.lastOrNull { it.visibleStart < nextSpan.visibleStart }?.visibleStart
                    ?: nextSpan.visibleStart
            }
        }
        // Past the last kept span (trailing fold): the last marker line.
        return markerSpans.lastOrNull()?.visibleStart ?: visibleText.length
    }

    fun visibleToOriginal(offset: Int): Int {
        val v = offset.coerceIn(0, visibleText.length)
        for (marker in markerSpans) {
            if (v in marker.visibleStart until marker.visibleEnd) return marker.originalAnchor
        }
        for (span in keptSpans) {
            val visibleEnd = span.visibleStart + (span.originalEnd - span.originalStart)
            if (v in span.visibleStart until visibleEnd) return span.originalStart + (v - span.visibleStart)
        }
        return originalLength
    }
}
