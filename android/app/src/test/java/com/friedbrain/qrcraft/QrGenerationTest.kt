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
            "WIFI:T:WPA;S:Home;P:secret123;;",
            buildQrPayload(QrInput(QrType.WIFI, wifiName = "Home", wifiPassword = "secret123"))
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
        val payload = buildQrPayload(QrInput(QrType.CONTACT, contactName = "Aman Verma", contactPhone = "+1 234 567 8901", contactEmail = "a@example.com"))
        assertTrue(payload!!.contains("BEGIN:VCARD"))
        assertTrue(payload.contains("FN:Aman Verma"))
        assertTrue(payload.contains("TEL;TYPE=CELL:+1 234 567 8901"))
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

    @Test
    fun textRejectsBlankAndOversizedContent() {
        assertTrue(validateQrInput(QrInput(QrType.TEXT, text = "   ")).containsKey("text"))
        assertTrue(validateQrInput(QrInput(QrType.TEXT, text = "x".repeat(2001))).containsKey("text"))
    }

    @Test
    fun wifiRejectsMissingSsidAndWeakWpaPassword() {
        assertTrue(validateQrInput(QrInput(QrType.WIFI, wifiName = "Home", wifiPassword = "short")).containsKey("wifiPassword"))
        assertTrue(validateQrInput(QrInput(QrType.WIFI, wifiName = "", wifiPassword = "password123")).containsKey("wifiName"))
    }

    @Test
    fun wifiAcceptsValidWpaAndOpenNetworks() {
        assertTrue(validateQrInput(QrInput(QrType.WIFI, wifiName = "Home", wifiPassword = "securepass8")).isEmpty())
        assertTrue(validateQrInput(QrInput(QrType.WIFI, wifiName = "Guest", wifiSecurity = "nopass")).isEmpty())
    }

    @Test
    fun wifiRejectsSsidLongerThanThirtyTwoUtf8Bytes() {
        assertTrue(validateQrInput(QrInput(QrType.WIFI, wifiName = "a".repeat(33), wifiPassword = "securepass8")).containsKey("wifiName"))
    }

    @Test
    fun contactRejectsInvalidPhoneAndEmail() {
        assertTrue(validateQrInput(QrInput(QrType.CONTACT, contactName = "Aman", contactPhone = "123")).containsKey("contactPhone"))
        assertTrue(validateQrInput(QrInput(QrType.CONTACT, contactName = "Aman", contactEmail = "not-an-email")).containsKey("contactEmail"))
    }

    @Test
    fun contactAcceptsValidPhoneOrEmail() {
        assertTrue(validateQrInput(QrInput(QrType.CONTACT, contactName = "Aman", contactPhone = "+91 98765 43210")).isEmpty())
        assertTrue(validateQrInput(QrInput(QrType.CONTACT, contactName = "Aman", contactEmail = "aman@example.com")).isEmpty())
    }

    @Test
    fun everyBrandPaletteHasStrongQrContrast() {
        qrColorPresets.forEach { preset ->
            assertTrue(preset.name, isHighContrastQrPalette(preset))
        }
    }

    @Test
    fun allQrModuleStylesAreAvailable() {
        assertEquals(
            setOf("Square", "Rounded", "Dots"),
            QrModuleStyle.entries.map { it.label }.toSet()
        )
    }

    @Test
    fun roundedModulesUseSoftenedSquareCornersNotCircularDots() {
        val moduleSize = 10f
        val roundedRadius = qrModuleCornerRadius(moduleSize)
        val dotRadius = qrModuleDotRadius(moduleSize)

        assertTrue(roundedRadius > 0f)
        assertTrue(roundedRadius < moduleSize / 4f)
        assertTrue(dotRadius > roundedRadius)
    }


    @Test
    fun emailPayloadEncodesSubjectAndBody() {
        assertEquals("mailto:aman@example.com?subject=Hello%20there&body=Meet%20at%2010%3A00",
            buildQrPayload(QrInput(QrType.EMAIL, emailAddress = "aman@example.com", emailSubject = "Hello there", emailBody = "Meet at 10:00")))
    }

    @Test
    fun emailRejectsInvalidAddress() {
        assertTrue(validateQrInput(QrInput(QrType.EMAIL, emailAddress = "not-an-email")).containsKey("emailAddress"))
    }

    @Test
    fun phonePayloadKeepsInternationalPrefix() {
        assertEquals("tel:+919876543210", buildQrPayload(QrInput(QrType.PHONE, phoneNumber = "+91 98765 43210")))
    }

    @Test
    fun phoneRejectsInvalidNumber() {
        assertNull(buildQrPayload(QrInput(QrType.PHONE, phoneNumber = "123")))
    }

    @Test
    fun smsPayloadContainsNumberAndMessage() {
        assertEquals("SMSTO:+919876543210:Hello there",
            buildQrPayload(QrInput(QrType.SMS, smsNumber = "+91 98765 43210", smsMessage = "Hello there")))
    }

    @Test
    fun smsRejectsInvalidNumberAndOversizedMessage() {
        assertTrue(validateQrInput(QrInput(QrType.SMS, smsNumber = "123")).containsKey("smsNumber"))
        assertTrue(validateQrInput(QrInput(QrType.SMS, smsNumber = "9876543210", smsMessage = "x".repeat(1001))).containsKey("smsMessage"))
    }
}
