package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StartupRepairTest {
    @Test
    fun `snapshot and restore markers without overwriting fresh state`() {
        val root = Files.createTempDirectory("repair-test").toFile()
        try {
            val marker = File(root, ".pocket-dev-stacks.json").apply { writeText("old") }
            val snapshotDir = File(root, "snapshot")
            assertEquals(1, snapshotRepairMarkers(listOf(marker), snapshotDir))
            marker.delete()
            assertEquals(1, restoreRepairMarkers(listOf(marker), snapshotDir))
            assertEquals("old", marker.readText())
            marker.writeText("fresh")
            assertEquals(0, restoreRepairMarkers(listOf(marker), snapshotDir))
            assertEquals("fresh", marker.readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `exec bits repair reports missing files`() {
        val root = Files.createTempDirectory("repair-exec").toFile()
        try {
            val binary = File(root, "node").apply { writeText("x"); setExecutable(false) }
            assertTrue(repairCoreExecBits(listOf(binary)))
            assertFalse(repairCoreExecBits(listOf(File(root, "missing"))))
        } finally {
            root.deleteRecursively()
        }
    }
}
