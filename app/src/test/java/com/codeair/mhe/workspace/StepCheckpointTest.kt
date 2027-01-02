package com.codeair.mhe.workspace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StepCheckpointTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `step checkpoint diff and undo to previous step`() {
        val filesDir = tempFolder.newFolder("files")
        val workspace = tempFolder.newFolder("ws")
        val main = File(workspace, "src/Main.kt").apply {
            parentFile?.mkdirs()
            writeText("fun main() { println(\"v1\") }\n")
        }
        val manager = WorkspaceCheckpointManager(filesDir)

        val step1 = manager.createStepCheckpoint(
            "proj", workspace, "1 file(s) changed", listOf("src/Main.kt"),
        )
        assertNotNull(step1)
        assertTrue(step1!!.isStepCheckpoint)
        assertEquals(listOf("src/Main.kt"), step1.modifiedFiles)

        // Agent step 2 edits the file and adds a new one.
        main.writeText("fun main() { println(\"v2\") }\n")
        File(workspace, "src/New.kt").writeText("class New\n")
        Thread.sleep(5)
        val step2 = manager.createStepCheckpoint(
            "proj", workspace, "2 file(s) changed", listOf("src/Main.kt", "src/New.kt"),
        )
        assertNotNull(step2)
        assertEquals(2, manager.listStepCheckpoints("proj").size)

        // Diff current workspace against step 1 shows both files.
        val diff = manager.diffCheckpoint("proj", step1.id, workspace)
        assertEquals(setOf("src/Main.kt", "src/New.kt"), diff.map { it.path }.toSet())
        assertTrue(diff.first { it.path == "src/Main.kt" }.additions >= 1)

        // Undo last step restores step 1 state and removes the added file.
        val undone = manager.undoToPreviousStep("proj", workspace)
        assertEquals(step1.id, undone?.id)
        assertTrue(main.readText().contains("v1"))
        assertTrue(!File(workspace, "src/New.kt").exists())

        // Roll forward again by restoring step 2 (checkpoints are kept).
        assertTrue(manager.rollbackToCheckpoint("proj", step2!!.id, workspace))
        assertTrue(main.readText().contains("v2"))
    }

    @Test
    fun `unchanged workspace does not copy a duplicate step checkpoint`() {
        val filesDir = tempFolder.newFolder("files2")
        val workspace = tempFolder.newFolder("ws2")
        File(workspace, "README.md").writeText("# Hi\n")
        val manager = WorkspaceCheckpointManager(filesDir)

        val first = manager.createStepCheckpoint("proj", workspace, "step")
        val second = manager.createStepCheckpoint("proj", workspace, "step again")
        assertEquals(first?.id, second?.id)
        assertEquals(1, manager.listStepCheckpoints("proj").size)
    }

    @Test
    fun `undo with no checkpoints is null`() {
        val manager = WorkspaceCheckpointManager(tempFolder.newFolder("files3"))
        val workspace = tempFolder.newFolder("ws3")
        assertNull(manager.undoToPreviousStep("proj", workspace))
    }
}
