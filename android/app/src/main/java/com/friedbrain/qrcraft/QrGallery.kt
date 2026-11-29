package com.friedbrain.qrcraft

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.util.UUID

/**
 * Metadata for one locally saved QR design.
 *
 * The Wi-Fi password is deliberately not a dedicated field. When a user explicitly
 * confirms saving a Wi-Fi QR, its complete payload is stored because it is required
 * to reproduce the code. The UI must warn that this payload contains the network key.
 */
data class QrGalleryEntry(
    val id: String,
    val title: String,
    val type: QrType,
    val payload: String,
    val text: String = "",
    val wifiName: String = "",
    val wifiSecurity: String = "WPA",
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val paletteIndex: Int,
    val moduleStyle: QrModuleStyle,
    val exportSize: Int,
    val includeLogo: Boolean,
    val logoFileName: String? = null,
    val logoEncrypted: Boolean = false,
    val imageEncrypted: Boolean = false,
    val imageFileName: String,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Creates an editor-owned copy of a gallery logo.
 * Gallery files must remain untouched when the editor replaces or resets its logo.
 */
fun createEditorLogoWorkingCopy(galleryLogo: File, targetDirectory: File): File {
    require(galleryLogo.isFile) { "The saved logo is missing." }
    if (!targetDirectory.exists()) {
        check(targetDirectory.mkdirs()) { "Could not prepare logo storage." }
    }
    val workingCopy = File.createTempFile("qrcraft_editor_logo_", ".png", targetDirectory)
    try {
        galleryLogo.inputStream().use { input ->
            workingCopy.outputStream().use { output -> input.copyTo(output) }
        }
        return workingCopy
    } catch (error: Exception) {
        workingCopy.delete()
        throw error
    }
}

/**
 * Small encryption boundary so repository tests can use deterministic in-memory storage.
 * Production uses an AES/GCM key held by Android Keystore.
 */
interface QrGalleryCrypto {
    fun encrypt(plainBytes: ByteArray): ByteArray
    fun decrypt(encryptedBytes: ByteArray): ByteArray
}

class AndroidKeystoreQrGalleryCrypto : QrGalleryCrypto {
    override fun encrypt(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plainBytes)
        return byteArrayOf(cipher.iv.size.toByte()) + cipher.iv + encrypted
    }

    override fun decrypt(encryptedBytes: ByteArray): ByteArray {
        require(encryptedBytes.size > 13) { "Encrypted gallery data is incomplete." }
        val ivLength = encryptedBytes[0].toInt() and 0xff
        require(ivLength in 12..16 && encryptedBytes.size > 1 + ivLength) {
            "Encrypted gallery data is invalid."
        }
        val iv = encryptedBytes.copyOfRange(1, 1 + ivLength)
        val ciphertext = encryptedBytes.copyOfRange(1 + ivLength, encryptedBytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val KEY_ALIAS = "qrcraft_gallery_aes_gcm_v1"
    }
}

private object NoOpQrGalleryCrypto : QrGalleryCrypto {
    override fun encrypt(plainBytes: ByteArray) = plainBytes
    override fun decrypt(encryptedBytes: ByteArray) = encryptedBytes
}

/** Decode gallery thumbnails at a bounded size instead of allocating export-sized bitmaps. */
fun decodeQrThumbnail(bytes: ByteArray, maxDimension: Int = 256): Bitmap? {
    if (bytes.isEmpty()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDimension * 2) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

fun createEditorLogoWorkingCopy(logoBytes: ByteArray, targetDirectory: File): File {
    require(logoBytes.isNotEmpty()) { "The saved logo is empty." }
    if (!targetDirectory.exists()) {
        check(targetDirectory.mkdirs()) { "Could not prepare logo storage." }
    }
    val workingCopy = File.createTempFile("qrcraft_editor_logo_", ".png", targetDirectory)
    try {
        workingCopy.writeBytes(logoBytes)
        return workingCopy
    } catch (error: Exception) {
        workingCopy.delete()
        throw error
    }
}

interface QrGalleryMetadataStore {
    fun read(): String
    fun write(value: String)
}

class SharedPreferencesQrGalleryMetadataStore(
    context: Context,
    private val crypto: QrGalleryCrypto = AndroidKeystoreQrGalleryCrypto()
) : QrGalleryMetadataStore {
    private val preferences = context.getSharedPreferences("qrcraft_gallery", Context.MODE_PRIVATE)

    @Synchronized
    override fun read(): String {
        val encrypted = preferences.getString("entries_encrypted", null)
        if (encrypted != null) {
            val bytes = android.util.Base64.decode(encrypted, android.util.Base64.NO_WRAP)
            return String(crypto.decrypt(bytes), Charsets.UTF_8)
        }
        val legacy = preferences.getString("entries", "[]") ?: "[]"
        if (legacy != "[]") {
            // One-time migration: encrypt existing metadata, then remove the plaintext value.
            val encoded = android.util.Base64.encodeToString(crypto.encrypt(legacy.toByteArray(Charsets.UTF_8)), android.util.Base64.NO_WRAP)
            check(preferences.edit().putString("entries_encrypted", encoded).remove("entries").commit()) {
                "Could not protect existing gallery data."
            }
        }
        return legacy
    }

    @Synchronized
    override fun write(value: String) {
        val previous = preferences.getString("entries_encrypted", null)
        val legacyPrevious = preferences.getString("entries", null)
        val encoded = android.util.Base64.encodeToString(crypto.encrypt(value.toByteArray(Charsets.UTF_8)), android.util.Base64.NO_WRAP)
        if (!preferences.edit().putString("entries_encrypted", encoded).remove("entries").commit()) {
            preferences.edit().apply {
                if (previous == null) remove("entries_encrypted") else putString("entries_encrypted", previous)
                if (legacyPrevious == null) remove("entries") else putString("entries", legacyPrevious)
            }.commit()
            error("Could not save encrypted gallery metadata.")
        }
    }
}

class QrGalleryRepository(
    private val directory: File,
    private val metadataStore: QrGalleryMetadataStore,
    private val crypto: QrGalleryCrypto = NoOpQrGalleryCrypto
) {
    private fun writeMetadata(value: String) {
        val previous = metadataStore.read()
        try {
            metadataStore.write(value)
        } catch (error: Exception) {
            runCatching { metadataStore.write(previous) }
            throw error
        }
    }

    @Synchronized
    fun list(): List<QrGalleryEntry> {
        val entries = decodeEntries(metadataStore.read())
        val stagedFiles = mutableListOf<File>()
        val legacyFiles = mutableListOf<File>()
        try {
            val migrated = entries.map { entry ->
                var updated = entry
                if (!updated.imageEncrypted && Regex("^qr-[a-f0-9-]{36}\\.png$").matches(updated.imageFileName)) {
                    val oldFile = File(directory, updated.imageFileName)
                    if (oldFile.isFile && oldFile.parentFile?.canonicalFile == directory.canonicalFile) {
                        val newName = updated.imageFileName.removeSuffix(".png") + ".enc"
                        val newFile = File(directory, newName)
                        FileOutputStream(newFile).use { output ->
                            output.write(crypto.encrypt(oldFile.readBytes()))
                            output.flush()
                            output.fd.sync()
                        }
                        stagedFiles.add(newFile)
                        legacyFiles.add(oldFile)
                        updated = updated.copy(imageFileName = newName, imageEncrypted = true)
                    }
                }
                val oldLogoName = updated.logoFileName
                if (oldLogoName != null && !updated.logoEncrypted &&
                    Regex("^qr-[a-f0-9-]{36}-logo\\.png$").matches(oldLogoName)
                ) {
                    val oldLogo = File(directory, oldLogoName)
                    if (oldLogo.isFile && oldLogo.parentFile?.canonicalFile == directory.canonicalFile) {
                        val newName = oldLogoName.removeSuffix(".png") + ".enc"
                        val newLogo = File(directory, newName)
                        FileOutputStream(newLogo).use { output ->
                            output.write(crypto.encrypt(oldLogo.readBytes()))
                            output.flush()
                            output.fd.sync()
                        }
                        stagedFiles.add(newLogo)
                        legacyFiles.add(oldLogo)
                        updated = updated.copy(logoFileName = newName, logoEncrypted = true)
                    }
                }
                updated
            }
            if (migrated != entries) writeMetadata(encodeEntries(migrated))
            legacyFiles.forEach { it.delete() }
            return migrated.sortedByDescending { it.updatedAt }
        } catch (error: Exception) {
            stagedFiles.forEach { it.delete() }
            throw error
        }
    }

    fun save(
        entry: QrGalleryEntry,
        pngBytes: ByteArray,
        confirmSensitiveWifi: Boolean = false,
        logoBytes: ByteArray? = null
    ): QrGalleryEntry {
        require(entry.title.trim().isNotEmpty()) { "Give this QR design a name." }
        require(entry.title.trim().length <= 40) { "Names must be 40 characters or fewer." }
        require(entry.payload.isNotBlank()) { "QR content is empty." }
        require(pngBytes.isNotEmpty()) { "QR image is empty." }
        require(entry.type != QrType.WIFI || confirmSensitiveWifi) {
            "Confirm saving this Wi-Fi QR because it contains the network password."
        }
        require(entry.paletteIndex in qrColorPresets.indices) { "Unknown colour palette." }
        require(entry.exportSize in listOf(640, 1024, 1600)) { "Unsupported export size." }

        if (!directory.exists()) check(directory.mkdirs()) { "Could not create gallery storage." }
        val safeId = UUID.randomUUID().toString()
        val encryptImage = entry.type == QrType.WIFI
        val fileName = "qr-$safeId.enc"
        val logoFileName = logoBytes?.takeIf { it.isNotEmpty() }?.let { "qr-$safeId-logo.enc" }
        val imageFile = File(directory, fileName)
        val logoFile = logoFileName?.let { File(directory, it) }
        val saved = entry.copy(
            id = safeId,
            title = entry.title.trim(),
            imageFileName = fileName,
            logoFileName = logoFileName,
            logoEncrypted = logoFileName != null,
            imageEncrypted = true,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        try {
            FileOutputStream(imageFile).use { output ->
                output.write(crypto.encrypt(pngBytes))
                output.flush()
                output.fd.sync()
            }
            if (logoFile != null && logoBytes != null) {
                FileOutputStream(logoFile).use { output ->
                    output.write(crypto.encrypt(logoBytes))
                    output.flush()
                    output.fd.sync()
                }
            }
            val entries = list() + saved
            writeMetadata(encodeEntries(entries))
            return saved
        } catch (error: Exception) {
            imageFile.delete()
            logoFile?.delete()
            throw error
        }
    }

    fun rename(id: String, title: String): QrGalleryEntry? {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Name cannot be empty." }
        require(cleanTitle.length <= 40) { "Names must be 40 characters or fewer." }
        val entries = list()
        val target = entries.firstOrNull { it.id == id } ?: return null
        val renamed = target.copy(title = cleanTitle, updatedAt = System.currentTimeMillis())
        writeMetadata(encodeEntries(entries.map { if (it.id == id) renamed else it }))
        return renamed
    }

    fun delete(id: String): Boolean {
        val entries = list()
        val target = entries.firstOrNull { it.id == id } ?: return false
        val imageFile = File(directory, target.imageFileName)
        check(!imageFile.exists() || imageFile.delete()) { "Could not delete the QR image. Try again." }
        val logoFile = target.logoFileName?.let { File(directory, it) }
        check(logoFile == null || !logoFile.exists() || logoFile.delete()) { "QR image deleted, but its logo could not be deleted. Try again." }
        // Keep metadata until image cleanup succeeds. If metadata persistence fails,
        // the now-missing PNG remains a retryable entry and the next delete can finish.
        writeMetadata(encodeEntries(entries.filterNot { it.id == id }))
        return true
    }

    fun loadLogoBytes(entry: QrGalleryEntry): ByteArray? {
        val name = entry.logoFileName ?: return null
        if (!Regex("^qr-[a-f0-9-]{36}-logo\\.(png|enc)$").matches(name)) return null
        val file = File(directory, name)
        if (!file.isFile || file.parentFile?.canonicalFile != directory.canonicalFile) return null
        return runCatching {
            val bytes = file.readBytes().takeIf { it.isNotEmpty() } ?: return@runCatching null
            if (entry.logoEncrypted) crypto.decrypt(bytes) else bytes
        }.getOrNull()
    }

    fun loadPng(entry: QrGalleryEntry): ByteArray? {
        val fileName = entry.imageFileName
        if (!Regex("^qr-[a-f0-9-]{36}\\.(png|enc)$").matches(fileName)) return null
        val file = File(directory, fileName)
        if (!file.isFile || file.parentFile?.canonicalFile != directory.canonicalFile) return null
        return runCatching {
            val bytes = file.readBytes().takeIf { it.isNotEmpty() } ?: return@runCatching null
            if (entry.imageEncrypted) crypto.decrypt(bytes) else bytes
        }.getOrNull()
    }

    fun saveBitmap(
        entry: QrGalleryEntry,
        bitmap: Bitmap,
        confirmSensitiveWifi: Boolean = false,
        logoFile: File? = null
    ): QrGalleryEntry {
        val bytes = java.io.ByteArrayOutputStream().use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Could not encode QR image." }
            output.toByteArray()
        }
        val logoBytes = logoFile?.takeIf { it.isFile }?.readBytes()
        return save(entry, bytes, confirmSensitiveWifi, logoBytes)
    }

    companion object {
        fun encodeEntries(entries: List<QrGalleryEntry>): String {
            val array = JSONArray()
            entries.forEach { entry ->
                array.put(JSONObject().apply {
                    put("id", entry.id)
                    put("title", entry.title)
                    put("type", entry.type.name)
                    put("payload", entry.payload)
                    put("text", entry.text)
                    put("wifiName", entry.wifiName)
                    put("wifiSecurity", entry.wifiSecurity)
                    put("contactName", entry.contactName)
                    put("contactPhone", entry.contactPhone)
                    put("contactEmail", entry.contactEmail)
                    put("paletteIndex", entry.paletteIndex)
                    put("moduleStyle", entry.moduleStyle.name)
                    put("exportSize", entry.exportSize)
                    put("includeLogo", entry.includeLogo)
                    put("logoFileName", entry.logoFileName)
                    put("logoEncrypted", entry.logoEncrypted)
                    put("imageEncrypted", entry.imageEncrypted)
                    put("imageFileName", entry.imageFileName)
                    put("createdAt", entry.createdAt)
                    put("updatedAt", entry.updatedAt)
                })
            }
            return array.toString()
        }

        fun decodeEntries(encoded: String): List<QrGalleryEntry> {
            val array = runCatching { JSONArray(encoded) }.getOrNull() ?: return emptyList()
            return buildList {
                for (index in 0 until array.length()) {
                    val item = runCatching { array.getJSONObject(index) }.getOrNull() ?: continue
                    val entry = runCatching {
                        QrGalleryEntry(
                            id = item.getString("id"),
                            title = item.getString("title"),
                            type = QrType.valueOf(item.getString("type")),
                            payload = item.getString("payload"),
                            text = item.optString("text"),
                            wifiName = item.optString("wifiName"),
                            wifiSecurity = item.optString("wifiSecurity", "WPA"),
                            contactName = item.optString("contactName"),
                            contactPhone = item.optString("contactPhone"),
                            contactEmail = item.optString("contactEmail"),
                            paletteIndex = item.getInt("paletteIndex"),
                            moduleStyle = QrModuleStyle.valueOf(item.getString("moduleStyle")),
                            exportSize = item.getInt("exportSize"),
                            includeLogo = item.getBoolean("includeLogo"),
                            logoFileName = item.optString("logoFileName").takeIf { it.isNotBlank() && it != "null" },
                            logoEncrypted = item.optBoolean("logoEncrypted", false),
                            imageEncrypted = item.optBoolean("imageEncrypted", false),
                            imageFileName = item.getString("imageFileName"),
                            createdAt = item.getLong("createdAt"),
                            updatedAt = item.getLong("updatedAt")
                        )
                    }.getOrNull()
                    if (entry != null && entry.id.isNotBlank() && entry.title.isNotBlank()) add(entry)
                }
            }
        }
    }
}

/** Filters by title, QR type or stored payload using case-insensitive matching. */
fun filterQrGalleryEntries(entries: List<QrGalleryEntry>, query: String): List<QrGalleryEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return entries
    return entries.filter {
        it.title.contains(needle, ignoreCase = true) ||
            it.type.label.contains(needle, ignoreCase = true) ||
            it.payload.contains(needle, ignoreCase = true)
    }
}

/** Reads the password back from an explicitly saved WIFI: payload without storing a separate password field. */
fun extractWifiPasswordFromPayload(payload: String): String {
    if (!payload.startsWith("WIFI:", ignoreCase = true)) return ""
    val encoded = payload.substringAfter("P:", "")
    val result = StringBuilder()
    var escaped = false
    for (char in encoded) {
        if (escaped) {
            result.append(char)
            escaped = false
        } else if (char == '\\') {
            escaped = true
        } else if (char == ';') {
            break
        } else {
            result.append(char)
        }
    }
    if (escaped) result.append('\\')
    return result.toString()
}
