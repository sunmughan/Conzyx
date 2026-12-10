package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Projects hub navigation: every sub-screen has exactly one parent, and the
 * list is the only root. Pins the back chain LIST <- NEW/IMPORT/UPDATE and
 * IMPORT <- IMPORT_GIT/IMPORT_GITHUB so a future screen cannot strand the
 * user with no way back.
 */
class ProjectSubScreenTest {

    @Test
    fun `list has no parent`() {
        assertNull(projectSubScreenParent(ProjectSubScreen.LIST))
    }

    @Test
    fun `new import and update go back to list`() {
        assertEquals(ProjectSubScreen.LIST, projectSubScreenParent(ProjectSubScreen.NEW))
        assertEquals(ProjectSubScreen.LIST, projectSubScreenParent(ProjectSubScreen.IMPORT))
        assertEquals(ProjectSubScreen.LIST, projectSubScreenParent(ProjectSubScreen.UPDATE))
    }

    @Test
    fun `git url and github go back to import`() {
        assertEquals(ProjectSubScreen.IMPORT, projectSubScreenParent(ProjectSubScreen.IMPORT_GIT))
        assertEquals(ProjectSubScreen.IMPORT, projectSubScreenParent(ProjectSubScreen.IMPORT_GITHUB))
    }
}
