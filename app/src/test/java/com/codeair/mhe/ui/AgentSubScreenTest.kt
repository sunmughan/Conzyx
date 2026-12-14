package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Agents hub: list, then Agent setup only. No role detail, run, or
 * team screen exists in this hub.
 */
class AgentSubScreenTest {

    @Test
    fun `list has no parent`() {
        assertNull(agentSubScreenParent(AgentSubScreen.LIST))
    }

    @Test
    fun `agent setup goes back to list`() {
        assertEquals(AgentSubScreen.LIST, agentSubScreenParent(AgentSubScreen.SETUP))
    }

    @Test
    fun `only list and setup screens exist`() {
        assertEquals(listOf("LIST", "SETUP"), AgentSubScreen.entries.map { it.name })
    }
}
