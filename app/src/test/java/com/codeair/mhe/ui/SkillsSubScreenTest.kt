package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Skills navigation: every sub-screen has exactly one parent,
 * and the list is the only root. Pins the back chain LIST <- DETAIL /
 * FOLDERS / FIND / ADD / TEMPLATES / UPDATES so a future screen cannot
 * strand the user with no way back.
 */
class SkillsSubScreenTest {

    @Test
    fun `skills list has no parent`() {
        assertNull(skillSubScreenParent(SkillSubScreen.LIST))
    }

    @Test
    fun `every skills sub-screen goes back to list`() {
        assertEquals(SkillSubScreen.LIST, skillSubScreenParent(SkillSubScreen.DETAIL))
        assertEquals(SkillSubScreen.LIST, skillSubScreenParent(SkillSubScreen.FOLDERS))
        assertEquals(SkillSubScreen.LIST, skillSubScreenParent(SkillSubScreen.FIND))
        assertEquals(SkillSubScreen.LIST, skillSubScreenParent(SkillSubScreen.ADD))
        assertEquals(SkillSubScreen.LIST, skillSubScreenParent(SkillSubScreen.TEMPLATES))
        assertEquals(SkillSubScreen.LIST, skillSubScreenParent(SkillSubScreen.UPDATES))
    }
}
