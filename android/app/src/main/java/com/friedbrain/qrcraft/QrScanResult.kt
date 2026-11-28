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

fun loadScanHistory(context: android.content.Context): List<String> {
    val encoded = context.getSharedPreferences("qrcraft_scans", android.content.Context.MODE_PRIVATE)
        .getString("history", "") ?: ""
    return encoded.split('\n')
        .filter { it.isNotBlank() }
        .mapNotNull { item ->
            runCatching {
                String(android.util.Base64.decode(item, android.util.Base64.DEFAULT), Charsets.UTF_8)
            }.getOrNull()
        }
        .take(20)
}

fun saveScanHistory(context: android.content.Context, history: List<String>) {
    val encoded = history.take(20).joinToString("\n") { item ->
        android.util.Base64.encodeToString(item.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
    }
    context.getSharedPreferences("qrcraft_scans", android.content.Context.MODE_PRIVATE)
        .edit()
        .putString("history", encoded)
        .apply()
}
