package com.friedbrain.qrcraft

fun sanitizeQrFileName(label: String): String {
    val safe = label.trim()
        .replace(Regex("[^A-Za-z0-9._-]+"), "-")
        .trim('-', '.', '_')
    return safe.ifBlank { "QRCraft-QR" }
}
