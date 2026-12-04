package com.codeair.mhe.ui.coordinators

import com.codeair.mhe.security.PermissionCategory
import com.codeair.mhe.security.PermissionLevel
import com.codeair.mhe.security.PermissionPolicyEngine
import com.codeair.mhe.security.PermissionRequest
import com.codeair.mhe.security.SecurityAuditLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Item 30 (rework): manual git push / file delete use PROMPT semantics, not
 * refuse. The toggles default off, and the engine's own default decision
 * for GIT_PUSH and FILE_DELETE is allowed=false, requiresPrompt=true — so
 * toggle off means "ask first", toggle on means "allow without prompting".
 *
 * The prompt gate itself is two pure pieces in GitCoordinator: the decision
 * ([gitPushNeedsConfirmation]) and the needs-confirmation signal the UI
 * detects ([isGitPushConfirmationRequired] over the
 * [GIT_PUSH_CONFIRM_REQUIRED_PREFIX] message). The full gitPush path needs
 * an Android Context (CoordinatorHost) so it cannot run on the plain JVM
 * here (no Robolectric in this module); the "touches no git" half is
 * structural — the git call sits after the early return — and the dialog
 * detection is pinned by the signal tests below. The delete half is a
 * one-line branch in the file context menu (dialog when off, immediate
 * delete when on) with no pure logic to extract, so it has no unit test
 * by design (Compose UI is not unit-tested here).
 */
class GitPushConfirmationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var engine: PermissionPolicyEngine

    @Before
    fun setUp() {
        val policyDir: File = tempFolder.newFolder("security_policies")
        engine = PermissionPolicyEngine(
            policyDir = policyDir,
            auditLogger = SecurityAuditLogger(policyDir),
        )
    }

    @Test
    fun `unconfirmed push with toggle off needs confirmation`() {
        assertTrue(gitPushNeedsConfirmation(allowGitPush = false, confirmed = false))
    }

    @Test
    fun `confirmed push with toggle off proceeds without confirmation`() {
        assertFalse(gitPushNeedsConfirmation(allowGitPush = false, confirmed = true))
    }

    @Test
    fun `allowed push proceeds without confirmation`() {
        assertFalse(gitPushNeedsConfirmation(allowGitPush = true, confirmed = false))
        assertFalse(gitPushNeedsConfirmation(allowGitPush = true, confirmed = true))
    }

    @Test
    fun `confirmation signal is detected only by its prefix`() {
        assertTrue(isGitPushConfirmationRequired("${GIT_PUSH_CONFIRM_REQUIRED_PREFIX}Push commits to remote?"))
        assertFalse(isGitPushConfirmationRequired("Push failed: remote rejected"))
        assertFalse(isGitPushConfirmationRequired(""))
        assertFalse(isGitPushConfirmationRequired("CONFIRM_REQUIRED without the colon"))
    }

    @Test
    fun `engine default for push and delete is prompt, not refuse`() {
        val push = engine.evaluatePermission(
            PermissionRequest(PermissionCategory.GIT_PUSH, "origin"),
        )
        assertFalse(push.allowed)
        assertTrue(push.requiresPrompt)

        val delete = engine.evaluatePermission(
            PermissionRequest(PermissionCategory.FILE_DELETE, "notes.txt"),
        )
        assertFalse(delete.allowed)
        assertTrue(delete.requiresPrompt)
    }

    @Test
    fun `toggle on writes ALWAYS and the engine allows without prompting`() {
        engine.grantPermission(PermissionCategory.GIT_PUSH, PermissionLevel.ALWAYS)
        assertEquals(PermissionLevel.ALWAYS, engine.getGlobalPolicy(PermissionCategory.GIT_PUSH))
        val push = engine.evaluatePermission(
            PermissionRequest(PermissionCategory.GIT_PUSH, "origin"),
        )
        assertTrue(push.allowed)
        assertFalse(push.requiresPrompt)

        engine.grantPermission(PermissionCategory.FILE_DELETE, PermissionLevel.ALWAYS)
        assertTrue(
            engine.evaluatePermission(
                PermissionRequest(PermissionCategory.FILE_DELETE, "notes.txt"),
            ).allowed,
        )
    }
}
