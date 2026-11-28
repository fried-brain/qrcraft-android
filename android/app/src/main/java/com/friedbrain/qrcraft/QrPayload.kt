package com.friedbrain.qrcraft

import java.net.URI

enum class QrType(val label: String) {
    URL("URL"),
    TEXT("Text"),
    WIFI("Wi-Fi"),
    CONTACT("Contact")
}

data class QrInput(
    val type: QrType,
    val text: String = "",
    val wifiName: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: String = "WPA",
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = ""
)

fun buildQrPayload(input: QrInput): String? {
    return when (input.type) {
        QrType.URL -> normalizeWebUrl(input.text)
        QrType.TEXT -> input.text.trim().takeIf { it.isNotEmpty() }
        QrType.WIFI -> {
            val name = input.wifiName.trim()
            if (name.isEmpty()) null
            else {
                val security = input.wifiSecurity
                val password = if (security == "nopass") "" else input.wifiPassword
                "WIFI:T:$security;S:${escapeWifi(name)};P:${escapeWifi(password)};;"
            }
        }
        QrType.CONTACT -> {
            val name = input.contactName.trim()
            val phone = input.contactPhone.trim()
            val email = input.contactEmail.trim()
            if (name.isEmpty() || (phone.isEmpty() && email.isEmpty())) null
            else buildString {
                appendLine("BEGIN:VCARD")
                appendLine("VERSION:3.0")
                appendLine("FN:${escapeVCard(name)}")
                if (phone.isNotEmpty()) appendLine("TEL;TYPE=CELL:${escapeVCard(phone)}")
                if (email.isNotEmpty()) appendLine("EMAIL:${escapeVCard(email)}")
                append("END:VCARD")
            }
        }
    }
}

private fun escapeWifi(value: String): String = buildString {
    value.forEach { character ->
        if (character in charArrayOf('\\', ';', ',', ':', '"')) append('\\')
        append(character)
    }
}

private fun escapeVCard(value: String): String = value
    .replace("\\", "\\\\")
    .replace(";", "\\;")
    .replace(",", "\\,")
    .replace("\n", "\\n")


/**
 * Returns a normalized HTTP(S) URL, or null when the input is not a web address.
 * Bare domains are upgraded to HTTPS; arbitrary words are never treated as hosts.
 */
fun normalizeWebUrl(value: String): String? {
    val raw = value.trim()
    if (raw.isEmpty() || raw.any { it.isWhitespace() }) return null

    val hasScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:").containsMatchIn(raw)
    val candidate = if (hasScheme) raw else "https://$raw"

    val parsed = runCatching { URI(candidate) }.getOrNull() ?: return null
    val scheme = parsed.scheme?.lowercase() ?: return null
    if (scheme != "http" && scheme != "https") return null
    if (parsed.rawUserInfo != null) return null

    val host = parsed.host?.lowercase() ?: return null
    if (host.isBlank() || host.startsWith(".") || host.endsWith("..")) return null
    if (host != "localhost") {
        val labels = host.removeSuffix(".").split(".")
        if (labels.size < 2 || labels.any { label ->
            label.isBlank() || label.length > 63 ||
                !label.first().isLetterOrDigit() || !label.last().isLetterOrDigit() ||
                label.any { !(it.isLetterOrDigit() || it == '-') }
        }) return null
        if (labels.last().length < 2) return null
    }
    if (parsed.port !in -1..65535) return null
    return parsed.toASCIIString()
}
