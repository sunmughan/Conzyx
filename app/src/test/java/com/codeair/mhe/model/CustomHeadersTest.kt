package com.codeair.mhe.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomHeadersTest {
    @Test
    fun `parses name value lines and drops bad and auth headers`() {
        val parsed = parseCustomHeaders(
            "X-Team: codeair\nAuthorization: Bearer secret\nbad line\nX-Region: in\n: novalue",
        )
        assertEquals(mapOf("X-Team" to "codeair", "X-Region" to "in"), parsed)
    }
}
