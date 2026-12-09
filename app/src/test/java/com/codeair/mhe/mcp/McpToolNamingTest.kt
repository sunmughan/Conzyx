package com.codeair.mhe.mcp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** §8.12: only mutating tool names get the confirm note. */
class McpToolNamingTest {

    @Test
    fun `merge and create tools are mutating`() {
        assertTrue(isMutatingMcpToolName("merge_pull_request"))
        assertTrue(isMutatingMcpToolName("create_pull_request"))
        assertTrue(isMutatingMcpToolName("run_command"))
        assertTrue(isMutatingMcpToolName("delete_issue"))
    }

    @Test
    fun `read tools are not mutating`() {
        assertFalse(isMutatingMcpToolName("list_repos"))
        assertFalse(isMutatingMcpToolName("get_workflow_run"))
        assertFalse(isMutatingMcpToolName("list_issues"))
        assertFalse(isMutatingMcpToolName("search_repositories"))
    }
}
