package com.codeair.mhe.security

import com.codeair.mhe.model.ExecutionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ToolPermissionsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun gateway(): Pair<PermissionPolicyEngine, SafetyGateway> {
        val policyDir = tempFolder.newFolder("security-${System.nanoTime()}")
        val workspace = tempFolder.newFolder("workspace-${System.nanoTime()}")
        File(workspace, "src").mkdirs()
        val engine = PermissionPolicyEngine(policyDir = policyDir)
        return engine to SafetyGateway(policyEngine = engine, workspaceRoot = workspace)
    }

    @Test
    fun `defaults preserve existing behaviour`() {
        val settings = ToolPermissionSettings()
        ToolCategory.entries.forEach {
            assertEquals(ToolPermission.ALLOW, settings.permissionFor(it))
        }
        val (_, gateway) = gateway()
        assertEquals(
            SafetyVerdict.ALLOW,
            gateway.authorize(SafetyOperation.FileOp(FileOpKind.WRITE, "src/Main.kt")).verdict,
        )
        assertEquals(
            SafetyVerdict.ALLOW,
            gateway.authorize(SafetyOperation.ShellExec("ls")).verdict,
        )
    }

    @Test
    fun `settings round trip through stored map`() {
        val settings = ToolPermissionSettings()
            .with(ToolCategory.EDIT, ToolPermission.ASK)
            .with(ToolCategory.BROWSER, ToolPermission.DENY)
        assertEquals(settings, ToolPermissionSettings.fromStoredMap(settings.toStoredMap()))
        // Unknown stored values never widen or break settings.
        assertEquals(
            ToolPermissionSettings(),
            ToolPermissionSettings.fromStoredMap(mapOf("EDIT" to "MAYBE", "NOPE" to "DENY")),
        )
    }

    @Test
    fun `tool settings persist in policy file`() {
        val policyDir = tempFolder.newFolder("persist")
        val engine = PermissionPolicyEngine(policyDir = policyDir)
        engine.setToolPermission(ToolCategory.COMMAND, ToolPermission.ASK)
        engine.setToolPermission(ToolCategory.READ, ToolPermission.DENY)

        val reloaded = PermissionPolicyEngine(policyDir = policyDir)
        assertEquals(ToolPermission.ASK, reloaded.getToolPermissions().command)
        assertEquals(ToolPermission.DENY, reloaded.getToolPermissions().read)
        assertEquals(ToolPermission.ALLOW, reloaded.getToolPermissions().edit)
    }

    @Test
    fun `deny blocks edit read command and browser`() {
        val (engine, gateway) = gateway()
        engine.setToolPermission(ToolCategory.EDIT, ToolPermission.DENY)
        engine.setToolPermission(ToolCategory.READ, ToolPermission.DENY)
        engine.setToolPermission(ToolCategory.COMMAND, ToolPermission.DENY)
        engine.setToolPermission(ToolCategory.BROWSER, ToolPermission.DENY)

        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.FileOp(FileOpKind.WRITE, "src/Main.kt")).verdict,
        )
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.FileOp(FileOpKind.READ, "src/Main.kt")).verdict,
        )
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.ShellExec("ls")).verdict,
        )
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.BrowserOp("https://example.com")).verdict,
        )
    }

    @Test
    fun `deny wins over an older grant`() {
        val (engine, gateway) = gateway()
        engine.grantPermission(PermissionCategory.FILE_WRITE, PermissionLevel.ALWAYS)
        engine.setToolPermission(ToolCategory.EDIT, ToolPermission.DENY)
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.FileOp(FileOpKind.WRITE, "src/Main.kt")).verdict,
        )
    }

    @Test
    fun `ask prompts once and a grant stops re-asking the same target`() {
        val (engine, gateway) = gateway()
        engine.setToolPermission(ToolCategory.EDIT, ToolPermission.ASK)
        val operation = SafetyOperation.FileOp(FileOpKind.WRITE, "src/Main.kt")

        assertEquals(SafetyVerdict.PROMPT, gateway.authorize(operation, sessionId = "s1").verdict)

        gateway.recordGrant(
            operation,
            PermissionLevel.SESSION,
            sessionId = "s1",
            targetPattern = gateway.narrowPatternFor(operation),
        )
        assertEquals(SafetyVerdict.ALLOW, gateway.authorize(operation, sessionId = "s1").verdict)
        // A different file still asks.
        assertEquals(
            SafetyVerdict.PROMPT,
            gateway.authorize(
                SafetyOperation.FileOp(FileOpKind.WRITE, "src/Other.kt"),
                sessionId = "s1",
            ).verdict,
        )
    }

    @Test
    fun `allow still prompts for delete baseline`() {
        val (_, gateway) = gateway()
        assertEquals(
            SafetyVerdict.PROMPT,
            gateway.authorize(SafetyOperation.FileOp(FileOpKind.DELETE, "src/Main.kt")).verdict,
        )
    }

    @Test
    fun `browser shell command answers to browser setting`() {
        val (engine, gateway) = gateway()
        engine.setToolPermission(ToolCategory.BROWSER, ToolPermission.DENY)
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.ShellExec("pocket-browser open https://example.com")).verdict,
        )
        assertEquals(
            SafetyVerdict.ALLOW,
            gateway.authorize(SafetyOperation.ShellExec("ls")).verdict,
        )
    }

    @Test
    fun `full access launch answers to every category`() {
        val (engine, gateway) = gateway()
        val launch = SafetyOperation.ShellExec("agy --dangerously-skip-permissions", fullAccess = true)
        assertEquals(SafetyVerdict.ALLOW, gateway.authorize(launch).verdict)

        engine.setToolPermission(ToolCategory.EDIT, ToolPermission.DENY)
        val denied = gateway.authorize(launch)
        assertEquals(SafetyVerdict.DENY, denied.verdict)
        assertTrue(denied.reason.contains("Edit"))

        engine.setToolPermission(ToolCategory.EDIT, ToolPermission.ASK)
        assertEquals(SafetyVerdict.PROMPT, gateway.authorize(launch).verdict)
    }

    @Test
    fun `plan mode denies edits and mutating commands, allows reads`() {
        val (_, gateway) = gateway()
        gateway.registerSessionMode("plan-1", ExecutionMode.PLAN)

        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(
                SafetyOperation.FileOp(FileOpKind.WRITE, "src/Main.kt"),
                sessionId = "plan-1",
            ).verdict,
        )
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(
                SafetyOperation.FileOp(FileOpKind.DELETE, "src/Main.kt"),
                sessionId = "plan-1",
            ).verdict,
        )
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.ShellExec("echo hi > file.txt"), sessionId = "plan-1").verdict,
        )
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(SafetyOperation.ShellExec("./gradlew assembleDebug"), sessionId = "plan-1").verdict,
        )
        assertEquals(
            SafetyVerdict.ALLOW,
            gateway.authorize(
                SafetyOperation.FileOp(FileOpKind.READ, "src/Main.kt"),
                sessionId = "plan-1",
            ).verdict,
        )
        assertEquals(
            SafetyVerdict.ALLOW,
            gateway.authorize(SafetyOperation.ShellExec("git status"), sessionId = "plan-1").verdict,
        )
        assertEquals(
            SafetyVerdict.ALLOW,
            gateway.authorize(
                SafetyOperation.BrowserOp("https://example.com", readOnly = true),
                sessionId = "plan-1",
            ).verdict,
        )
        assertEquals(
            SafetyVerdict.DENY,
            gateway.authorize(
                SafetyOperation.BrowserOp("https://example.com", readOnly = false),
                sessionId = "plan-1",
            ).verdict,
        )
        // Other sessions are unaffected.
        assertEquals(
            SafetyVerdict.ALLOW,
            gateway.authorize(
                SafetyOperation.FileOp(FileOpKind.WRITE, "src/Main.kt"),
                sessionId = "build-1",
            ).verdict,
        )
        gateway.clearSessionMode("plan-1")
        assertNull(gateway.sessionMode("plan-1"))
    }

    @Test
    fun `read only command classifier is conservative`() {
        assertTrue(isReadOnlyCommand("ls -la"))
        assertTrue(isReadOnlyCommand("cat src/Main.kt | head -20"))
        assertTrue(isReadOnlyCommand("git diff"))
        assertTrue(isReadOnlyCommand("git log --oneline -5"))
        assertTrue(isReadOnlyCommand("grep -rn TODO src"))
        assertTrue(isReadOnlyCommand("find src -name '*.kt'"))

        assertFalse(isReadOnlyCommand("rm file.txt"))
        assertFalse(isReadOnlyCommand("ls > out.txt"))
        assertFalse(isReadOnlyCommand("cat a.txt && rm a.txt"))
        assertFalse(isReadOnlyCommand("sed -i s/a/b/ file.txt"))
        assertFalse(isReadOnlyCommand("git commit -m x"))
        assertFalse(isReadOnlyCommand("git push"))
        assertFalse(isReadOnlyCommand("find src -delete"))
        assertFalse(isReadOnlyCommand("npm install"))
        assertFalse(isReadOnlyCommand("python3 script.py"))
        assertFalse(isReadOnlyCommand("pocket-browser open https://example.com"))
        assertFalse(isReadOnlyCommand(""))
    }

    @Test
    fun `tool name categories cover bridges`() {
        assertEquals(ToolCategory.READ, toolCategoryForToolName("Read"))
        assertEquals(ToolCategory.READ, toolCategoryForToolName("read_file"))
        assertEquals(ToolCategory.EDIT, toolCategoryForToolName("Edit"))
        assertEquals(ToolCategory.EDIT, toolCategoryForToolName("write_file"))
        assertEquals(ToolCategory.COMMAND, toolCategoryForToolName("Bash"))
        assertEquals(ToolCategory.COMMAND, toolCategoryForToolName("run_shell"))
        assertEquals(ToolCategory.BROWSER, toolCategoryForToolName("WebFetch"))
        assertEquals(ToolCategory.BROWSER, toolCategoryForToolName("browser_click"))
    }
}
