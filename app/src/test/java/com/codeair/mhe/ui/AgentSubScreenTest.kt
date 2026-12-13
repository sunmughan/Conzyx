package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Agents hub navigation: the list is the only root; one agent's screen
 * (detail + live run + agent setup together) and the team screen both
 * go back to the list. Pins the back chain so a future screen cannot
 * strand the user with no way back.
 */
class AgentSubScreenTest {

    @Test
    fun `list has no parent`() {
        assertNull(agentSubScreenParent(AgentSubScreen.LIST))
    }

    @Test
    fun `agent screen goes back to list`() {
        assertEquals(AgentSubScreen.LIST, agentSubScreenParent(AgentSubScreen.DETAIL))
    }

    @Test
    fun `team goes back to list`() {
        assertEquals(AgentSubScreen.LIST, agentSubScreenParent(AgentSubScreen.TEAM))
    }
}
