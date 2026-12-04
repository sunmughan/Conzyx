package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files

/** Generates zero bytes on demand so cap tests never allocate the capped sizes. */
private class GeneratedBytes(private var remaining: Long) : InputStream() {
    override fun read(): Int {
        if (remaining <= 0) return -1
        remaining--
        return 0
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (remaining <= 0) return -1
        val n = minOf(len.toLong(), remaining).toInt()
        b.fill(0, off, off + n)
        remaining -= n
        return n
    }
}

private object NullOutput : OutputStream() {
    override fun write(b: Int) = Unit
    override fun write(b: ByteArray, off: Int, len: Int) = Unit
}

/**
 * Folder import must enforce the same caps as the zip path: 50 MB per file
 * and 500 MB total. Tested through copyCappedSkillFile, the exact function
 * copyDocumentTree calls per file, so no test needs Android file access.
 */
class SkillManagerFolderCapsTest {

    private val mb = 1024L * 1024L

    private fun tempDir(): File = Files.createTempDirectory("skill-folder-caps-test").toFile()

    @Test
    fun smallFilesCopyAndAccumulateTotal() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            val total = longArrayOf(0L)
            manager.copyCappedSkillFile(GeneratedBytes(1024), NullOutput, "a.txt", total)
            manager.copyCappedSkillFile(GeneratedBytes(2048), NullOutput, "b.txt", total)
            assertEquals(3072L, total[0])
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun singleFileOver50MbIsRejectedNamingTheLimit() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            try {
                manager.copyCappedSkillFile(GeneratedBytes(51 * mb), NullOutput, "blob.bin", longArrayOf(0L))
                fail("Expected per-file size rejection")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message.orEmpty().contains("50 MB"))
                assertTrue(e.message.orEmpty().contains("blob.bin"))
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun totalOver500MbIsRejectedNamingTheLimit() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            val total = longArrayOf(0L)
            repeat(10) {
                manager.copyCappedSkillFile(GeneratedBytes(50 * mb), NullOutput, "part$it.bin", total)
            }
            assertEquals(500 * mb, total[0])
            try {
                manager.copyCappedSkillFile(GeneratedBytes(50 * mb), NullOutput, "part10.bin", total)
                fail("Expected total size rejection")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message.orEmpty().contains("500 MB"))
            }
        } finally {
            root.deleteRecursively()
        }
    }
}
