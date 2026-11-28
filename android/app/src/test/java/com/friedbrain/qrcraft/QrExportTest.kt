package com.friedbrain.qrcraft

import org.junit.Assert.assertEquals
import org.junit.Test

class QrExportTest {
    @Test
    fun sanitizesLabelsForPngFileNames() {
        assertEquals("Contact-Aman-Verma", sanitizeQrFileName("Contact: Aman / Verma"))
    }

    @Test
    fun usesFallbackWhenLabelHasNoSafeCharacters() {
        assertEquals("QRCraft-QR", sanitizeQrFileName("///"))
    }
}
