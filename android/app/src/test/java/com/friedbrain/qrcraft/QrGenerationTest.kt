package com.friedbrain.qrcraft

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrGenerationTest {
    @Test
    fun generatesQrMatrixForText() {
        val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            "https://example.com",
            com.google.zxing.BarcodeFormat.QR_CODE,
            256,
            256
        )
        assertTrue(matrix.width > 0)
        assertTrue(matrix.height > 0)
    }

    @Test
    fun urlAddsHttpsWhenSchemeIsMissing() {
        assertEquals("https://example.com", buildQrPayload(QrInput(QrType.URL, text = "example.com")))
    }

    @Test
    fun urlPreservesExistingScheme() {
        assertEquals("http://example.com", buildQrPayload(QrInput(QrType.URL, text = "http://example.com")))
    }

    @Test
    fun textPayloadIsTrimmed() {
        assertEquals("Hello world", buildQrPayload(QrInput(QrType.TEXT, text = " Hello world ")))
    }

    @Test
    fun emptyTextIsRejected() {
        assertNull(buildQrPayload(QrInput(QrType.TEXT, text = "   ")))
    }

    @Test
    fun wifiPayloadIncludesNetworkAndPassword() {
        assertEquals(
            "WIFI:T:WPA;S:Home;P:secret;;",
            buildQrPayload(QrInput(QrType.WIFI, wifiName = "Home", wifiPassword = "secret"))
        )
    }

    @Test
    fun openWifiHasNoPassword() {
        assertEquals(
            "WIFI:T:nopass;S:Guest;P:;;",
            buildQrPayload(QrInput(QrType.WIFI, wifiName = "Guest", wifiPassword = "ignored", wifiSecurity = "nopass"))
        )
    }

    @Test
    fun contactPayloadContainsVCardFields() {
        val payload = buildQrPayload(QrInput(QrType.CONTACT, contactName = "Aman Verma", contactPhone = "12345", contactEmail = "a@example.com"))
        assertTrue(payload!!.contains("BEGIN:VCARD"))
        assertTrue(payload.contains("FN:Aman Verma"))
        assertTrue(payload.contains("TEL;TYPE=CELL:12345"))
        assertTrue(payload.contains("EMAIL:a@example.com"))
        assertTrue(payload.endsWith("END:VCARD"))
    }

    @Test
    fun contactRequiresNameAndOneContactMethod() {
        assertNull(buildQrPayload(QrInput(QrType.CONTACT, contactName = "Aman")))
        assertNull(buildQrPayload(QrInput(QrType.CONTACT, contactPhone = "12345")))
    }
    @Test
    fun urlRejectsPlainText() {
        assertNull(buildQrPayload(QrInput(QrType.URL, text = "hello")))
    }

    @Test
    fun urlRejectsMalformedAddressesAndSpaces() {
        assertNull(buildQrPayload(QrInput(QrType.URL, text = "https://")))
        assertNull(buildQrPayload(QrInput(QrType.URL, text = "not a website")))
        assertNull(buildQrPayload(QrInput(QrType.URL, text = "example..com")))
    }

    @Test
    fun urlRejectsUnsupportedSchemes() {
        assertNull(buildQrPayload(QrInput(QrType.URL, text = "ftp://example.com")))
        assertNull(buildQrPayload(QrInput(QrType.URL, text = "javascript:alert(1)")))
    }

    @Test
    fun urlAcceptsValidDomainAndPath() {
        assertEquals(
            "https://example.com/path?q=hello",
            buildQrPayload(QrInput(QrType.URL, text = "example.com/path?q=hello"))
        )
    }

}
