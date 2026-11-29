package com.friedbrain.qrcraft

import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.json.JSONArray

class QrGalleryTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    private class MemoryMetadataStore(var value: String = "[]") : QrGalleryMetadataStore {
        var failNextWriteAfterPublishing = false
        override fun read(): String = value
        override fun write(value: String) {
            this.value = value
            if (failNextWriteAfterPublishing) {
                failNextWriteAfterPublishing = false
                error("simulated disk failure after in-memory publication")
            }
        }
    }

    private fun entry(type: QrType = QrType.TEXT) = QrGalleryEntry(
        id = "draft",
        title = "  My QR  ",
        type = type,
        payload = if (type == QrType.WIFI) "WIFI:T:WPA;S:Home;P:secret123;;" else "Hello",
        text = if (type == QrType.TEXT) "Hello" else "",
        wifiName = if (type == QrType.WIFI) "Home" else "",
        paletteIndex = 0,
        moduleStyle = QrModuleStyle.SQUARE,
        exportSize = 1024,
        includeLogo = false,
        imageFileName = "draft.png",
        createdAt = 1L,
        updatedAt = 1L
    )

    @Test fun metadataRoundTripsAllNonSecretDesignSettings() {
        val original = entry().copy(
            title = "Poster",
            paletteIndex = 2,
            moduleStyle = QrModuleStyle.ROUNDED,
            exportSize = 1600,
            includeLogo = true,
            imageFileName = "qr-12345678-1234-1234-1234-123456789abc.png"
        )
        val decoded = QrGalleryRepository.decodeEntries(QrGalleryRepository.encodeEntries(listOf(original)))
        assertEquals(listOf(original), decoded)
    }

    @Test fun malformedMetadataAndMalformedRowsAreIgnored() {
        assertTrue(QrGalleryRepository.decodeEntries("not json").isEmpty())
        val mixed = JSONArray().put("bad row").put(org.json.JSONObject().put("id", "incomplete"))
        assertTrue(QrGalleryRepository.decodeEntries(mixed.toString()).isEmpty())
    }

    @Test fun saveWritesPngAndMetadataAndTrimsTitle() {
        val directory = temporaryFolder.newFolder("gallery")
        val store = MemoryMetadataStore()
        val repository = QrGalleryRepository(directory, store)
        val saved = repository.save(entry(), byteArrayOf(1, 2, 3))
        assertEquals("My QR", saved.title)
        assertTrue(File(directory, saved.imageFileName).exists())
        assertArrayEquals(byteArrayOf(1, 2, 3), repository.loadPng(saved))
        assertEquals(saved, repository.list().single())
    }

    private class TestGalleryCrypto : QrGalleryCrypto {
        override fun encrypt(plainBytes: ByteArray): ByteArray = plainBytes.map { (it.toInt() xor 0x5a).toByte() }.toByteArray()
        override fun decrypt(encryptedBytes: ByteArray): ByteArray = encrypt(encryptedBytes)
    }

    @Test fun wifiSaveRequiresExplicitConfirmationAndDoesNotStorePasswordField() {
        val store = MemoryMetadataStore()
        val repository = QrGalleryRepository(temporaryFolder.newFolder("wifi"), store)
        try {
            repository.save(entry(QrType.WIFI), byteArrayOf(1, 2, 3))
            fail("Wi-Fi QR save must require confirmation")
        } catch (_: IllegalArgumentException) { }
        val saved = repository.save(entry(QrType.WIFI), byteArrayOf(1, 2, 3), confirmSensitiveWifi = true)
        val json = org.json.JSONArray(store.value).getJSONObject(0)
        assertFalse(json.has("wifiPassword"))
        assertTrue(saved.payload.contains("secret123"))
    }

    @Test fun wifiQrImageIsEncryptedAtRestAndDecryptsForGallery() {
        val directory = temporaryFolder.newFolder("encrypted-wifi")
        val repository = QrGalleryRepository(directory, MemoryMetadataStore(), TestGalleryCrypto())
        val png = "PNG:WIFI:T:WPA;S:Home;P:secret123;;".toByteArray()
        val saved = repository.save(entry(QrType.WIFI), png, confirmSensitiveWifi = true)
        val stored = File(directory, saved.imageFileName).readBytes()
        assertTrue(saved.imageEncrypted)
        assertTrue(saved.imageFileName.endsWith(".enc"))
        assertFalse(stored.contentEquals(png))
        assertArrayEquals(png, repository.loadPng(saved))
    }

    @Test fun urlQrImagesAndCustomLogosAreEncryptedAtRest() {
        val directory = temporaryFolder.newFolder("encrypted-url-and-logo")
        val repository = QrGalleryRepository(directory, MemoryMetadataStore(), TestGalleryCrypto())
        val png = "URL QR PNG".toByteArray()
        val logo = "custom logo PNG".toByteArray()
        val saved = repository.save(entry(), png, logoBytes = logo)
        assertTrue(saved.imageEncrypted)
        assertTrue(saved.logoEncrypted)
        assertFalse(File(directory, saved.imageFileName).readBytes().contentEquals(png))
        assertFalse(File(directory, saved.logoFileName!!).readBytes().contentEquals(logo))
        assertArrayEquals(png, repository.loadPng(saved))
        assertArrayEquals(logo, repository.loadLogoBytes(saved))
    }

    @Test fun legacyWifiGalleryImageIsMigratedToEncryptedStorage() {
        val directory = temporaryFolder.newFolder("legacy-wifi")
        val store = MemoryMetadataStore()
        val originalPng = "legacy WIFI QR image".toByteArray()
        val oldName = "qr-12345678-1234-1234-1234-123456789abc.png"
        File(directory, oldName).writeBytes(originalPng)
        val legacy = entry(QrType.WIFI).copy(
            id = "12345678-1234-1234-1234-123456789abc",
            imageFileName = oldName,
            imageEncrypted = false
        )
        store.value = QrGalleryRepository.encodeEntries(listOf(legacy))
        val repository = QrGalleryRepository(directory, store, TestGalleryCrypto())

        val migrated = repository.list().single()
        assertTrue(migrated.imageEncrypted)
        assertTrue(migrated.imageFileName.endsWith(".enc"))
        assertFalse(File(directory, oldName).exists())
        assertFalse(File(directory, migrated.imageFileName).readBytes().contentEquals(originalPng))
        assertArrayEquals(originalPng, repository.loadPng(migrated))
    }

    @Test fun renameValidatesTitleAndUpdatesEntry() {
        val repository = QrGalleryRepository(temporaryFolder.newFolder("rename"), MemoryMetadataStore())
        val saved = repository.save(entry(), byteArrayOf(1))
        assertEquals("Renamed", repository.rename(saved.id, " Renamed ")?.title)
        try {
            repository.rename(saved.id, "   ")
            fail("Blank title must be rejected")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun deleteRemovesMetadataAndImage() {
        val directory = temporaryFolder.newFolder("delete")
        val repository = QrGalleryRepository(directory, MemoryMetadataStore())
        val saved = repository.save(entry(), byteArrayOf(1))
        assertTrue(repository.delete(saved.id))
        assertTrue(repository.list().isEmpty())
        assertFalse(File(directory, saved.imageFileName).exists())
        assertFalse(repository.delete(saved.id))
    }

    @Test fun customLogoIsStoredAndRestoredWithItsGalleryDesign() {
        val directory = temporaryFolder.newFolder("logos")
        val repository = QrGalleryRepository(directory, MemoryMetadataStore())
        val logo = File(temporaryFolder.root, "custom-logo.png").apply { writeBytes(byteArrayOf(9, 8, 7)) }
        val saved = repository.save(entry(), byteArrayOf(1, 2, 3), logoBytes = logo.readBytes())
        assertNotNull(saved.logoFileName)
        assertTrue(saved.logoEncrypted)
        assertArrayEquals(byteArrayOf(9, 8, 7), repository.loadLogoBytes(saved))
        val restored = QrGalleryRepository.decodeEntries(QrGalleryRepository.encodeEntries(listOf(saved))).single()
        assertEquals(saved.logoFileName, restored.logoFileName)
    }

    @Test fun deletingEditorWorkingCopyDoesNotDeleteGalleryOwnedLogo() {
        val directory = temporaryFolder.newFolder("gallery-owned-logo")
        val repository = QrGalleryRepository(directory, MemoryMetadataStore(), TestGalleryCrypto())
        val logo = File(temporaryFolder.root, "saved-design-logo.png").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val saved = repository.save(entry(), byteArrayOf(1, 2, 3), logoBytes = logo.readBytes())
        val galleryOwnedLogo = File(directory, saved.logoFileName!!)
        val editorWorkingCopy = createEditorLogoWorkingCopy(repository.loadLogoBytes(saved)!!, temporaryFolder.root)

        assertTrue(editorWorkingCopy.delete())
        assertTrue(galleryOwnedLogo.exists())
        assertFalse(galleryOwnedLogo.readBytes().contentEquals(byteArrayOf(4, 5, 6)))
        assertArrayEquals(byteArrayOf(4, 5, 6), repository.loadLogoBytes(saved))
    }

    @Test fun failedMetadataSaveRollsBackPublishedValueAndPng() {
        val directory = temporaryFolder.newFolder("rollback")
        val store = MemoryMetadataStore().apply { failNextWriteAfterPublishing = true }
        val repository = QrGalleryRepository(directory, store)
        try {
            repository.save(entry(), byteArrayOf(1, 2, 3))
            fail("Expected metadata persistence to fail")
        } catch (_: IllegalStateException) { }
        assertTrue(repository.list().isEmpty())
        assertTrue(directory.listFiles().orEmpty().isEmpty())
    }

    @Test fun deleteCanBeRetriedWhenMetadataWriteFailsAfterPngRemoval() {
        val directory = temporaryFolder.newFolder("delete-retry")
        val store = MemoryMetadataStore()
        val repository = QrGalleryRepository(directory, store)
        val saved = repository.save(entry(), byteArrayOf(1, 2, 3))
        store.failNextWriteAfterPublishing = true
        try {
            repository.delete(saved.id)
            fail("Expected metadata persistence to fail")
        } catch (_: IllegalStateException) { }
        // The rollback leaves a visible cleanup record even though the PNG is gone.
        assertEquals(saved.id, repository.list().single().id)
        assertTrue(repository.delete(saved.id))
        assertTrue(repository.list().isEmpty())
    }

    @Test fun missingAndUnsafeImageFilesReturnNull() {
        val repository = QrGalleryRepository(temporaryFolder.newFolder("missing"), MemoryMetadataStore())
        val saved = entry().copy(imageFileName = "../outside.png")
        assertNull(repository.loadPng(saved))
        assertNull(repository.loadPng(entry()))
    }

    @Test fun blankOrOversizedTitlesAreRejected() {
        val repository = QrGalleryRepository(temporaryFolder.newFolder("titles"), MemoryMetadataStore())
        listOf(" ", "x".repeat(41)).forEach { title ->
            try {
                repository.save(entry().copy(title = title), byteArrayOf(1))
                fail("Invalid title should be rejected")
            } catch (_: IllegalArgumentException) { }
        }
    }
    @Test fun searchMatchesTitleTypeAndPayloadCaseInsensitively() {
        val items = listOf(
            entry().copy(id = "1", title = "Work Link"),
            entry(QrType.WIFI).copy(id = "2", title = "Guest Network"),
            entry().copy(id = "3", title = "Personal Note", payload = "Meet at the station")
        )
        assertEquals("1", filterQrGalleryEntries(items, "work link").single().id)
        assertEquals("2", filterQrGalleryEntries(items, "WI-FI").single().id)
        assertEquals("3", filterQrGalleryEntries(items, "STATION").single().id)
        assertEquals(3, filterQrGalleryEntries(items, " ").size)
    }

    @Test fun wifiPasswordCanBeRestoredFromSavedPayloadWithoutMetadataField() {
        assertEquals("p;ass", extractWifiPasswordFromPayload("WIFI:T:WPA;S:Home;P:p\\;ass;;"))
        assertEquals("pass123", extractWifiPasswordFromPayload("WIFI:T:WPA;S:Home;P:pass123;;"))
        assertEquals("a\\b", extractWifiPasswordFromPayload("WIFI:T:WPA;S:Home;P:a\\\\b;;"))
        assertEquals("", extractWifiPasswordFromPayload("WIFI:T:nopass;S:Guest;P:;;"))
    }

}
