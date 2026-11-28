package com.friedbrain.qrcraft

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrGlassThemeTest {
    @Test fun navigationHasThreeDistinctDestinations() {
        assertEquals(listOf("Home", "Create", "Gallery"), QrDestination.entries.map { it.label })
        assertEquals(3, QrDestination.entries.map { it.name }.toSet().size)
    }

    @Test fun brandGradientUsesDistinctIconInspiredColours() {
        assertNotEquals(QrGlassTheme.violet, QrGlassTheme.blue)
        assertNotEquals(QrGlassTheme.blue, QrGlassTheme.magenta)
        assertTrue(QrGlassTheme.background.alpha > 0.99f)
        assertTrue(QrGlassTheme.surface.alpha < 1f)
    }
}
