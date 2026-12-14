package com.codeair.mhe.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    @Test fun `fresh install does not show`() = assertFalse(shouldShowWhatsNew(0, 92))
    @Test fun `update shows once`() = assertTrue(shouldShowWhatsNew(91, 92))
    @Test fun `same version does not show again`() = assertFalse(shouldShowWhatsNew(92, 92))
}
