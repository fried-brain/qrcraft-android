package com.friedbrain.qrcraft

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertTrue
import org.junit.Test

class QrGenerationTest {
    @Test
    fun generatesQrMatrixForText() {
        val matrix = QRCodeWriter().encode("https://example.com", BarcodeFormat.QR_CODE, 256, 256)
        assertTrue(matrix.width > 0)
        assertTrue(matrix.height > 0)
    }
}
