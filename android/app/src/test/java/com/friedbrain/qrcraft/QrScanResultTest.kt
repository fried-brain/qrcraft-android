package com.friedbrain.qrcraft

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrScanResultTest {
    @Test
    fun trimsScannedContent() {
        assertEquals("https://example.com", normalizeScannedContent("  https://example.com\n"))
    }

    @Test
    fun detectsHttpAndHttpsLinks() {
        assertTrue(isScannedWebUrl("https://example.com/path"))
        assertTrue(isScannedWebUrl("http://example.com"))
    }

    @Test
    fun doesNotTreatPlainTextAsAWebLink() {
        assertFalse(isScannedWebUrl("namaste"))
        assertFalse(isScannedWebUrl("mailto:test@example.com"))
    }

    @Test
    fun historyMovesNewestToTopAndRemovesDuplicates() {
        assertEquals(
            listOf("new", "older"),
            appendScanHistory(listOf("older", "new"), "new")
        )
    }

    @Test
    fun historyIsLimitedToTwentyItems() {
        val previous = (1..25).map { "item-$it" }
        assertEquals(20, appendScanHistory(previous, "new").size)
    }
}
