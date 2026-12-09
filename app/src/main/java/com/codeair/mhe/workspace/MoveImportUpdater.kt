package com.codeair.mhe.workspace

import java.io.File

/**
 * §6.11: when a file (or folder) is moved, the imports that point at it
 * are rewritten in the same commit. Pure file logic: resolves relative
 * import specifiers (`from './x'`, `require('../x')`, dynamic `import()`,
 * side-effect imports) against the move, and rewrites them to the new
 * relative path — preserving whether the original specifier carried a
 * file extension. Package imports (`import com.foo.Bar`, bare `react`)
 * are path-independent and are never touched.
 *
 * Only text files up to 1 MB are scanned; `.git`, `node_modules`,
 * `build`, `.gradle`, `.idea` and `target` are skipped.
 */
object MoveImportUpdater {

    private val SKIP_DIRS = setOf(".git", "node_modules", "build", ".gradle", ".idea", "target")
    private const val MAX_SCAN_BYTES = 1_000_000L
    private const val MAX_SCAN_FILES = 2_000

    // One pattern per import shape; group 1 is the specifier itself.
    private val SPECIFIER_PATTERNS = listOf(
        Regex("""from\s+["'](\.[^"']+)["']"""),
        Regex("""import\s+["'](\.[^"']+)["']"""),
        Regex("""import\s*\(\s*["'](\.[^"']+)["']"""),
        Regex("""require\s*\(\s*["'](\.[^"']+)["']"""),
        Regex("""export\s+[^;]*?from\s+["'](\.[^"']+)["']"""),
    )

    /**
     * Rewrites imports of [oldRel] to [newRel] in every scanned file under
     * [root]. [oldRel]/[newRel] are workspace-relative paths with `/`.
     * Returns the workspace-relative paths of the files that changed.
     */
    fun updateImports(root: File, oldRel: String, newRel: String): List<String> {
        val old = oldRel.trim('/').replace('\\', '/')
        val new = newRel.trim('/').replace('\\', '/')
        if (old.isEmpty() || new.isEmpty() || old == new) return emptyList()
        val updated = mutableListOf<String>()
        root.walkTopDown()
            .onEnter { dir -> dir == root || dir.name !in SKIP_DIRS }
            .filter { it.isFile && it.length() <= MAX_SCAN_BYTES }
            .take(MAX_SCAN_FILES)
            .forEach { file ->
                val rel = file.relativeTo(root).invariantSeparatorsPath
                if (rewriteFile(file, rel, old, new)) updated += rel
            }
        return updated
    }

    private fun rewriteFile(file: File, fileRel: String, old: String, new: String): Boolean {
        val bytes = file.readBytes()
        // Binary guard: a NUL byte in the head means "not text".
        if (bytes.take(8192).any { it == 0.toByte() }) return false
        val text = String(bytes, Charsets.UTF_8)
        val importerDir = fileRel.substringBeforeLast('/', "")
        var rewritten = text
        var changed = false
        for (pattern in SPECIFIER_PATTERNS) {
            rewritten = pattern.replace(rewritten) { match ->
                val spec = match.groupValues[1]
                val mapped = mapSpecifier(spec, importerDir, old, new) ?: return@replace match.value
                changed = true
                match.value.replace(spec, mapped)
            }
        }
        if (!changed) return false
        file.writeText(rewritten)
        return true
    }

    /**
     * Maps one relative specifier to its new value, or null when it does
     * not point at the moved entry. [importerDir] is the importing file's
     * workspace-relative directory ("" for the root).
     */
    internal fun mapSpecifier(spec: String, importerDir: String, old: String, new: String): String? {
        val resolved = resolveRelative(importerDir, spec) ?: return null
        val target = when {
            resolved == old -> new
            // Extensionless import of the moved file ("./old-name" for old-name.ts).
            resolved == old.substringBeforeLast('.', old) && '.' in old.substringAfterLast('/') -> new.substringBeforeLast('.', new)
            // Index import of a moved folder ("./components" for components/index.ts).
            resolved == old.substringBeforeLast('/', old) && old.substringAfterLast('/').startsWith("index.") -> new.substringBeforeLast('/', new)
            // Import of a file inside a moved folder.
            resolved.startsWith("$old/") -> new + resolved.removePrefix(old)
            else -> return null
        }
        val hadExtension = '.' in spec.substringAfterLast('/')
        val withExtension = if (hadExtension) target else target.substringBeforeLast('.', target)
        return toRelativeSpecifier(importerDir, withExtension)
    }

    /** Resolves "./x" / "../x" against [importerDir] to a workspace-relative path, or null. */
    internal fun resolveRelative(importerDir: String, spec: String): String? {
        if (!spec.startsWith(".")) return null
        val base = if (importerDir.isEmpty()) emptyList() else importerDir.split('/')
        val parts = ArrayDeque(base)
        for (segment in spec.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (parts.isEmpty()) return null else parts.removeLast()
                else -> parts.addLast(segment)
            }
        }
        return parts.joinToString("/")
    }

    /** Workspace-relative [target] as a specifier from [importerDir] ("./x", "../x"). */
    internal fun toRelativeSpecifier(importerDir: String, target: String): String {
        val from = if (importerDir.isEmpty()) emptyList() else importerDir.split('/')
        val to = target.split('/')
        var common = 0
        while (common < from.size && common < to.size && from[common] == to[common]) common++
        val ups = List(from.size - common) { ".." }
        val downs = to.drop(common)
        val joined = (ups + downs).joinToString("/")
        return if (joined.startsWith(".")) joined else "./$joined"
    }
}
