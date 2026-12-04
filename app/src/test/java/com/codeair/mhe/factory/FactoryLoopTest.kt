package com.codeair.mhe.factory

import com.codeair.mhe.factory.blueprint.AppFactoryBlueprintEngine
import com.codeair.mhe.factory.build.ApkSignatureVerifier
import com.codeair.mhe.factory.build.ApksignerLocator
import com.codeair.mhe.factory.build.CleanBuildVerifier
import com.codeair.mhe.factory.build.CommandResult
import com.codeair.mhe.factory.build.CommandRunner
import com.codeair.mhe.factory.build.SignatureTool
import com.codeair.mhe.factory.model.AppBlueprint
import com.codeair.mhe.factory.model.AppFramework
import com.codeair.mhe.factory.model.BuildMode
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.time.Duration

/** Scriptable CommandRunner fake for factory tests. */
class FakeCommandRunner(
    private val handler: (command: List<String>, workingDir: File) -> CommandResult,
) : CommandRunner {
    val invocations = mutableListOf<Pair<List<String>, File>>()

    override fun run(command: List<String>, workingDir: File, timeout: Duration): CommandResult {
        invocations.add(command to workingDir)
        return handler(command, workingDir)
    }

    companion object {
        fun succeeding(output: String = "ok"): FakeCommandRunner =
            FakeCommandRunner { cmd, _ -> CommandResult(cmd, 0, output) }

        fun failing(exitCode: Int = 1, output: String = "simulated failure"): FakeCommandRunner =
            FakeCommandRunner { cmd, _ -> CommandResult(cmd, exitCode, output) }
    }
}

private fun testBlueprint(framework: AppFramework = AppFramework.ANDROID_COMPOSE): AppBlueprint =
    AppBlueprint(
        id = "test-blueprint",
        name = "Notes App",
        packageName = "com.pocketdev.notesapp",
        description = "A simple notes app with a list screen",
        framework = framework,
        buildMode = BuildMode.ON_DEVICE,
        entities = listOf(
            com.codeair.mhe.factory.model.DataEntitySpec(
                name = "Note",
                tableName = "notes",
                fields = listOf(
                    com.codeair.mhe.factory.model.DataEntityField("id", "String", primaryKey = true),
                    com.codeair.mhe.factory.model.DataEntityField("title", "String"),
                    com.codeair.mhe.factory.model.DataEntityField("body", "String"),
                ),
            )
        ),
        endpoints = listOf(
            com.codeair.mhe.factory.model.ApiEndpointSpec("GET", "/api/notes", "List notes", responseModel = "List<Note>"),
        ),
        screens = listOf(
            com.codeair.mhe.factory.model.ScreenSpec("NotesScreen", "notes", "Notes", "All notes"),
            com.codeair.mhe.factory.model.ScreenSpec("NoteEditorScreen", "note_editor", "Editor", "Edit a note"),
        ),
        buildConfig = com.codeair.mhe.factory.model.BuildConfigSpec(
            applicationId = "com.pocketdev.notesapp",
            appName = "Notes App",
        ),
        playStoreMetadata = com.codeair.mhe.factory.model.PlayStoreMetadataSpec(
            title = "Notes App",
            shortDescription = "A simple notes app",
            fullDescription = "A simple notes app with a list screen.",
            contactEmail = "dev@example.com",
            privacyPolicyUrl = "https://example.com/privacy",
        ),
    )

private fun fakeApk(tempDir: File): File =
    File(tempDir, "app-release.apk").apply { writeBytes(ByteArray(64) { 0x41 }) }

/** Writes an executable fake `apksigner` shell script printing canned output. */
private fun fakeApksignerScript(dir: File, exitCode: Int, stdout: String): File {
    val script = File(dir, "apksigner").apply {
        writeText("#!/bin/sh\nprintf '%s' '$stdout'\nexit $exitCode\n")
        setExecutable(true)
    }
    return script
}

private val cannedVerifyOutput = """
    Verifies
    Verified using v1 scheme (JAR signing): true
    Verified using v2 scheme (APK Signature Scheme v2): true
    Number of signers: 1
    Signer #1 certificate DN: CN=Test Signer, OU=Conzyx
    Signer #1 certificate SHA-256 digest: ab:cd:ef:01:23:45:67:89:ab:cd:ef:01:23:45:67:89:ab:cd:ef:01:23:45:67:89:ab:cd:ef:01:23:45:67:89
    WARNING: META-INF/MANIFEST.MF is missing
""".trimIndent()

class ApkSignatureVerifierTest {

    @Test(expected = IllegalArgumentException::class)
    fun verifyApk_missingFile_throwsHonestly() {
        ApkSignatureVerifier.verifyApk(File("/nonexistent/app.apk"))
    }

    @Test
    fun verifyApk_noTooling_reportsUnavailableHonestly() {
        val tempDir = Files.createTempDirectory("sigtest").toFile()
        try {
            val apk = fakeApk(tempDir)
            val result = ApkSignatureVerifier.verifyApk(apk, locator = ApksignerLocator { null })
            assertFalse(result.verified)
            assertFalse(result.toolAvailable)
            assertEquals(SignatureTool.NONE, result.toolUsed)
            assertNull(result.signerCertSha256)
            assertTrue(result.warnings.isNotEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun verifyApk_parsesSignerInfoFromRealToolOutput() {
        val tempDir = Files.createTempDirectory("sigtest").toFile()
        try {
            val apk = fakeApk(tempDir)
            val script = fakeApksignerScript(tempDir, 0, cannedVerifyOutput)
            val result = ApkSignatureVerifier.verifyApk(apk, locator = ApksignerLocator { script })
            assertTrue(result.toolAvailable)
            assertEquals(SignatureTool.APKSIGNER, result.toolUsed)
            assertTrue(result.verified)
            assertEquals("CN=Test Signer, OU=Conzyx", result.signerDn)
            assertEquals(
                "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789",
                result.signerCertSha256,
            )
            assertEquals(1, result.warnings.size)
            assertTrue(result.warnings[0].contains("MANIFEST.MF"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun verifyApk_failedVerification_reportsInvalid() {
        val tempDir = Files.createTempDirectory("sigtest").toFile()
        try {
            val apk = fakeApk(tempDir)
            val script = fakeApksignerScript(tempDir, 1, "DOES NOT VERIFY\nERROR: No signature found")
            val result = ApkSignatureVerifier.verifyApk(apk, locator = ApksignerLocator { script })
            assertTrue(result.toolAvailable)
            assertFalse(result.verified)
            assertNull(result.signerCertSha256)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun makeAab(dir: File, withBundleConfig: Boolean, withBase: Boolean): File {
        val aab = File(dir, "app.aab")
        ZipOutputStream(aab.outputStream()).use { zip ->
            if (withBundleConfig) {
                zip.putNextEntry(ZipEntry("BundleConfig.pb"))
                zip.write(byteArrayOf(1, 2, 3))
                zip.closeEntry()
            }
            if (withBase) {
                zip.putNextEntry(ZipEntry("base/manifest/AndroidManifest.xml"))
                zip.write("<manifest/>".toByteArray())
                zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry("BUNDLE-METADATA/com.test/version"))
            zip.write("1".toByteArray())
            zip.closeEntry()
        }
        return aab
    }

    @Test
    fun validateAab_acceptsWellFormedBundle() {
        val tempDir = Files.createTempDirectory("aabtest").toFile()
        try {
            val result = ApkSignatureVerifier.validateAab(makeAab(tempDir, withBundleConfig = true, withBase = true))
            assertTrue(result.valid)
            assertTrue(result.hasBundleConfig)
            assertTrue(result.baseModuleEntries > 0)
            assertNull(result.error)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun validateAab_rejectsMissingBundleConfig() {
        val tempDir = Files.createTempDirectory("aabtest").toFile()
        try {
            val result = ApkSignatureVerifier.validateAab(makeAab(tempDir, withBundleConfig = false, withBase = true))
            assertFalse(result.valid)
            assertFalse(result.hasBundleConfig)
            assertNotNull(result.error)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun validateAab_rejectsNonZip() {
        val tempDir = Files.createTempDirectory("aabtest").toFile()
        try {
            val bogus = File(tempDir, "bogus.aab").apply { writeText("not a zip") }
            val result = ApkSignatureVerifier.validateAab(bogus)
            assertFalse(result.valid)
            assertNotNull(result.error)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

class CleanBuildVerifierTest {

    private fun scaffoldedProject(dir: File) {
        File(dir, "settings.gradle.kts").writeText("// settings")
        File(dir, "src/main.kt").apply { parentFile.mkdirs(); writeText("fun main() {}") }
        File(dir, "gradlew").apply { writeText("#!/bin/sh\necho gradle\n"); setExecutable(true) }
        // Build outputs that must be stripped in the clean copy.
        File(dir, "build/outputs/app.apk").apply { parentFile.mkdirs(); writeBytes(ByteArray(10)) }
        File(dir, ".gradle/cache.bin").apply { parentFile.mkdirs(); writeBytes(ByteArray(10)) }
    }

    @Test
    fun verify_missingGradlew_failsHonestly() {
        val tempDir = Files.createTempDirectory("cleantest").toFile()
        try {
            val result = CleanBuildVerifier.verify(tempDir, commandRunner = FakeCommandRunner.succeeding())
            assertFalse(result.success)
            assertNull(result.cleanDir)
            assertTrue(result.taskResults.isEmpty())
            assertTrue(result.error!!.contains("Gradle wrapper"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun verify_allTasksSucceed_reportsSuccess() {
        val tempDir = Files.createTempDirectory("cleantest").toFile()
        try {
            scaffoldedProject(tempDir)
            val runner = FakeCommandRunner.succeeding("BUILD SUCCESSFUL")
            val result = CleanBuildVerifier.verify(
                tempDir, tasks = listOf("clean", "assembleDebug"), commandRunner = runner,
            )
            assertTrue(result.success)
            assertEquals(2, result.taskResults.size)
            assertTrue(result.taskResults.all { it.success })
            assertNull(result.error)
            // Tasks ran in order against the staged clean dir, not the source.
            assertEquals(listOf("clean", "assembleDebug"), runner.invocations.map { it.first[2] })
            assertNotEquals(tempDir.absolutePath, runner.invocations[0].second.absolutePath)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun verify_stopsAtFirstFailedTask() {
        val tempDir = Files.createTempDirectory("cleantest").toFile()
        try {
            scaffoldedProject(tempDir)
            val runner = FakeCommandRunner { cmd, _ ->
                val task = cmd[2]
                if (task == "clean") CommandResult(cmd, 1, "clean failed: lock held", false)
                else CommandResult(cmd, 0, "ok", false)
            }
            val result = CleanBuildVerifier.verify(tempDir, commandRunner = runner)
            assertFalse(result.success)
            assertEquals(1, result.taskResults.size) // stopped after 'clean'
            assertEquals("clean", result.taskResults[0].task)
            assertNotNull(result.failureDiagnosis)
            assertTrue(result.failureDiagnosis!!.contains("lock held"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun copyClean_stripsBuildOutputs() {
        val tempDir = Files.createTempDirectory("cleantest").toFile()
        val target = Files.createTempDirectory("cleantarget").toFile()
        try {
            scaffoldedProject(tempDir)
            CleanBuildVerifier.copyClean(tempDir, target)
            assertTrue(File(target, "settings.gradle.kts").isFile)
            assertTrue(File(target, "src/main.kt").isFile)
            assertTrue(File(target, "gradlew").isFile)
            assertFalse("build/ must be stripped", File(target, "build").exists())
            assertFalse(".gradle/ must be stripped", File(target, ".gradle").exists())
        } finally {
            tempDir.deleteRecursively()
            target.deleteRecursively()
        }
    }
}
