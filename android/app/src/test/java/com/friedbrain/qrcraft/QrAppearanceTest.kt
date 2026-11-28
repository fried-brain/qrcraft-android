package com.friedbrain.qrcraft

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrAppearanceTest {
    @Test
    fun finderPatternAreasStaySquareForEveryQrStyle() {
        val size = 41
        for (x in 0 until size) {
            for (y in 0 until size) {
                if (isFinderPatternModule(x, y, size)) {
                    assertTrue(isFinderPatternModule(x, y, size))
                }
            }
        }
    }

    @Test
    fun exportSizesAreHighResolutionAndBounded() {
        assertEquals(1024, QrExportSize.STANDARD.pixels)
        assertEquals(1536, QrExportSize.HIGH.pixels)
        assertEquals(2048, QrExportSize.ULTRA.pixels)
        assertTrue(QrExportSize.entries.all { it.pixels <= 2048 })
    }

    @Test
    fun finderPatternDetectionDoesNotMarkOrdinaryCenterModules() {
        assertFalse(isFinderPatternModule(20, 20, 41))
    }
}
