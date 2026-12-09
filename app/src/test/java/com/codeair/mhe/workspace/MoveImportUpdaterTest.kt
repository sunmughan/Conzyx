package com.codeair.mhe.workspace

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** §6.11: MoveImportUpdater rewrites only the imports that point at the moved entry. */
class MoveImportUpdaterTest {

    @Test
    fun `file move rewrites extensionless and extension imports`() {
        val root = Files.createTempDirectory("move-updater").toFile()
        try {
            File(root, "src/old-name.ts").apply { parentFile.mkdirs(); writeText("export const x = 1") }
            File(root, "src/app.ts").apply { writeText("import { x } from './old-name'\n") }
            File(root, "src/other.ts").apply { writeText("import { x } from './old-name.ts'\n") }
            File(root, "src/screens/page.ts").apply {
                parentFile.mkdirs()
                writeText("const m = require('../old-name')\n")
            }
            File(root, "src/unrelated.ts").apply { writeText("import React from 'react'\n") }

            val updated = MoveImportUpdater.updateImports(root, "src/old-name.ts", "src/components/checkpoint-list.ts")

            assertEquals(
                setOf("src/app.ts", "src/other.ts", "src/screens/page.ts"),
                updated.toSet(),
            )
            assertEquals("import { x } from './components/checkpoint-list'\n", File(root, "src/app.ts").readText())
            assertEquals("import { x } from './components/checkpoint-list.ts'\n", File(root, "src/other.ts").readText())
            assertEquals("const m = require('../components/checkpoint-list')\n", File(root, "src/screens/page.ts").readText())
            assertEquals("import React from 'react'\n", File(root, "src/unrelated.ts").readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `folder move remaps imports under it`() {
        val root = Files.createTempDirectory("move-updater-dir").toFile()
        try {
            File(root, "src/components/a.ts").apply { parentFile.mkdirs(); writeText("export const a = 1") }
            File(root, "src/app.ts").apply { writeText("import { a } from './components/a'\n") }

            val updated = MoveImportUpdater.updateImports(root, "src/components", "src/ui")

            assertEquals(listOf("src/app.ts"), updated)
            assertEquals("import { a } from './ui/a'\n", File(root, "src/app.ts").readText())
            assertTrue(File(root, "src/components/a.ts").exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `no match means no file is touched`() {
        val root = Files.createTempDirectory("move-updater-none").toFile()
        try {
            File(root, "a.ts").apply { writeText("import { x } from './other'\n") }
            val updated = MoveImportUpdater.updateImports(root, "src/moved.ts", "src/renamed.ts")
            assertTrue(updated.isEmpty())
            assertEquals("import { x } from './other'\n", File(root, "a.ts").readText())
        } finally {
            root.deleteRecursively()
        }
    }
}
