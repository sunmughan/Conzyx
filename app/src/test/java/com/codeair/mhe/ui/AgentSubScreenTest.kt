package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Agents hub navigation: every sub-screen has exactly one parent, and the
 * list is the only root. Pins the back chain LIST <- DETAIL <- RUN/TEAM/SETUP
 * so a future screen cannot strand the user with no way back.
 */
class AgentSubScreenTest {

    @Test
    fun `list has no parent`() {
        assertNull(agentSubScreenParent(AgentSubScreen.LIST))
    }

    @Test
    fun `detail goes back to list`() {
        assertEquals(AgentSubScreen.LIST, agentSubScreenParent(AgentSubScreen.DETAIL))
    }

    @Test
    fun `run team and setup go back to detail`() {
        assertEquals(AgentSubScreen.DETAIL, agentSubScreenParent(AgentSubScreen.RUN))
        assertEquals(AgentSubScreen.DETAIL, agentSubScreenParent(AgentSubScreen.TEAM))
        assertEquals(AgentSubScreen.DETAIL, agentSubScreenParent(AgentSubScreen.SETUP))
    }
}
