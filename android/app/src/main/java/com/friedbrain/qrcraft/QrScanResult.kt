package com.friedbrain.qrcraft

fun normalizeScannedContent(value: String): String = value.trim()

fun isScannedWebUrl(value: String): Boolean {
    val normalized = normalizeScannedContent(value)
    return normalized.startsWith("https://", ignoreCase = true) ||
        normalized.startsWith("http://", ignoreCase = true)
}

fun appendScanHistory(existing: List<String>, scanned: String, limit: Int = 20): List<String> {
    val value = normalizeScannedContent(scanned)
    if (value.isEmpty()) return existing.take(limit)
    return (listOf(value) + existing.filterNot { it == value }).take(limit)
}
