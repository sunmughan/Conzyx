package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files

/** §7.11 folder cap (20) and §7.3–7.8 built-in template install. */
class SkillManagerTemplateFoldersTest {

    private fun tempDir(): File = Files.createTempDirectory("skill-template-folders").toFile()

    @Test
    fun `cap allows 19 and blocks 20`() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            assertTrue(manager.canAddToFolder("Coding", mapOf("Coding" to 19)))
            assertFalse(manager.canAddToFolder("Coding", mapOf("Coding" to 20)))
            assertTrue(manager.canAddToFolder("Voice", emptyMap()))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `installing a template registers a real skill in its folder`() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            val template = BUILTIN_SKILL_TEMPLATES.first { it.name == "github-workflow-engine" }
            assertTrue(manager.installBuiltinTemplate(template, "GitHub"))
            assertFalse(manager.installBuiltinTemplate(template, "GitHub"))
            assertEquals("GitHub", manager.folderFor("github-workflow-engine"))
            assertTrue(File(root, "github-workflow-engine/SKILL.md").isFile)
            assertEquals(template.capabilities, manager.skillCapabilities("github-workflow-engine"))
            assertEquals("Coding", manager.folderFor("unknown-skill"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `setFolder refuses a full folder`() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            val template = BUILTIN_SKILL_TEMPLATES.first { it.name == "voice-commands" }
            assertTrue(manager.installBuiltinTemplate(template, "Coding"))

            // 20 other skills filed under Voice.
            val registry = JSONArray()
            val folders = JSONObject()
            for (i in 1..20) {
                val name = "voice-skill-$i"
                val dir = File(root, name).apply { mkdirs() }
                File(dir, "SKILL.md").writeText("# $name\n")
                registry.put(JSONObject().apply {
                    put("name", name)
                    put("description", "filler")
                    put("source", "test")
                    put("installedAtMillis", 0L)
                    put("path", dir.absolutePath)
                    put("enabled", true)
                })
                folders.put(name, "Voice")
            }
            registry.put(JSONObject().apply {
                put("name", "voice-commands")
                put("description", template.description)
                put("source", "built-in")
                put("installedAtMillis", 0L)
                put("path", File(root, "voice-commands").absolutePath)
                put("enabled", true)
            })
            File(root, "registry.json").writeText(registry.toString())
            File(root, "skill-folders.json").writeText(folders.toString())

            assertFalse(manager.setFolder("voice-commands", "Voice"))
            assertTrue(manager.setFolder("voice-commands", "Automation"))
            assertEquals("Automation", manager.folderFor("voice-commands"))
        } finally {
            root.deleteRecursively()
        }
    }
}
