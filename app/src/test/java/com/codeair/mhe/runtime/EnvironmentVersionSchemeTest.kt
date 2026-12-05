package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Settings Update buttons stayed lit forever because installed and
 * latest versions were compared in different schemes: installed markers
 * are bundle dates ("2026.10.1") while "latest" was the tool version
 * inside the bundle ("10.2"). These tests pin the contract: both sides
 * are bundle versions, and the legacy Android composite marker normalizes
 * to its bundle version.
 */
class EnvironmentVersionSchemeTest {

    @Test
    fun sameBundleVersionMeansNoUpdate() {
        assertFalse(isEnvironmentUpdateAvailable("2026.10.1", "2026.10.1"))
        assertFalse(isEnvironmentUpdateAvailable("2026.09.2 (pip 26.3)", "2026.09.2 (pip 26.3)"))
    }

    @Test
    fun newerBundleVersionMeansUpdate() {
        assertTrue(isEnvironmentUpdateAvailable("2026.09", "2026.09.1"))
        assertTrue(isEnvironmentUpdateAvailable("2026.09.2 (pip 25.0.1)", "2026.09.2 (pip 26.3)"))
    }

    @Test
    fun missingInstalledVersionMeansInstall() {
        assertTrue(isEnvironmentUpdateAvailable(null, "2026.10.1"))
    }

    @Test
    fun legacyAndroidCompositeMarkerNormalizesToBundleVersion() {
        assertEquals(
            "2026.09",
            normalizeAndroidToolsVersion("sdk36-build-tools35-gradle8.14.3-maven-2026.09"),
        )
    }

    @Test
    fun bundleVersionMarkerPassesThroughUnchanged() {
        assertEquals("2026.09.1", normalizeAndroidToolsVersion("2026.09.1"))
        assertEquals("", normalizeAndroidToolsVersion(""))
    }
}
