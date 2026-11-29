package com.friedbrain.qrcraft

import java.net.URI

enum class QrType(val label: String) {
    URL("URL"),
    TEXT("Text"),
    WIFI("Wi-Fi"),
    CONTACT("Contact"),
    EMAIL("Email"),
    PHONE("Phone"),
    SMS("SMS")
}

data class QrInput(
    val type: QrType,
    val text: String = "",
    val wifiName: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: String = "WPA",
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val emailAddress: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val phoneNumber: String = "",
    val smsNumber: String = "",
    val smsMessage: String = ""
)

fun buildQrPayload(input: QrInput): String? {
    if (validateQrInput(input).isNotEmpty()) return null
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
        QrType.EMAIL -> {
            val address = input.emailAddress.trim()
            val query = buildList {
                if (input.emailSubject.isNotBlank()) add("subject=${encodeMailComponent(input.emailSubject.trim())}")
                if (input.emailBody.isNotBlank()) add("body=${encodeMailComponent(input.emailBody.trim())}")
            }.joinToString("&")
            "mailto:$address" + if (query.isNotEmpty()) "?$query" else ""
        }
        QrType.PHONE -> "tel:${input.phoneNumber.filter { it.isDigit() || it == '+' }}"
        QrType.SMS -> {
            val number = input.smsNumber.filter { it.isDigit() || it == '+' }
            "SMSTO:$number:${input.smsMessage.trim()}"
        }
    }
}

private fun escapeWifi(value: String): String = buildString {
    value.forEach { character ->
        if (character in charArrayOf('\\', ';', ',', ':', '"')) append('\\')
        append(character)
    }
}

private fun encodeMailComponent(value: String): String =
    java.net.URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

private fun escapeVCard(value: String): String = value
    .replace("\\", "\\\\")
    .replace(";", "\\;")
    .replace(",", "\\,")
    .replace("\n", "\\n")



/** Field-level validation messages keyed by the input field name. */
fun validateQrInput(input: QrInput): Map<String, String> {
    val errors = linkedMapOf<String, String>()
    when (input.type) {
        QrType.URL -> if (normalizeWebUrl(input.text) == null) {
            errors["text"] = "Enter a valid website, such as example.com."
        }
        QrType.TEXT -> {
            if (input.text.isBlank()) errors["text"] = "Enter some text."
            else if (input.text.toByteArray(Charsets.UTF_8).size > 2000) {
                errors["text"] = "Text is too long. Keep it under 2,000 UTF-8 bytes."
            }
        }
        QrType.WIFI -> {
            val ssid = input.wifiName.trim()
            val ssidBytes = ssid.toByteArray(Charsets.UTF_8).size
            if (ssid.isEmpty()) errors["wifiName"] = "Enter your Wi-Fi network name."
            else if (ssidBytes > 32) errors["wifiName"] = "Wi-Fi names must be 32 bytes or fewer."
            else if (ssid.any { it.isISOControl() }) errors["wifiName"] = "Wi-Fi name contains unsupported control characters."

            when (input.wifiSecurity) {
                "WPA" -> {
                    val password = input.wifiPassword
                    val bytes = password.toByteArray(Charsets.UTF_8).size
                    if (password.isEmpty()) errors["wifiPassword"] = "Enter the Wi-Fi password, or choose Open."
                    else if (!(bytes in 8..63 || (password.length == 64 && password.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }))) {
                        errors["wifiPassword"] = "WPA password must be 8–63 characters, or 64 hexadecimal characters."
                    }
                }
                "WEP" -> {
                    val password = input.wifiPassword
                    val isHexKey = password.length in listOf(10, 26) &&
                        password.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }
                    val isTextKey = password.length in listOf(5, 13) && password.all { it.code in 32..126 }
                    if (!(isHexKey || isTextKey)) {
                        errors["wifiPassword"] = "WEP password must be 5 or 13 characters, or a 10/26-character hex key."
                    }
                }
                "nopass" -> Unit
                else -> errors["wifiSecurity"] = "Choose WPA, WEP or Open security."
            }
        }
        QrType.CONTACT -> {
            val name = input.contactName.trim()
            val phone = input.contactPhone.trim()
            val email = input.contactEmail.trim()
            if (name.isEmpty()) errors["contactName"] = "Enter the contact's name."
            else if (name.length > 100) errors["contactName"] = "Name must be 100 characters or fewer."

            if (phone.isEmpty() && email.isEmpty()) {
                errors["contactPhone"] = "Enter a phone number or email address."
                errors["contactEmail"] = "Enter a phone number or email address."
            } else if (phone.isNotEmpty() && !isValidPhoneNumber(phone)) {
                errors["contactPhone"] = "Enter a valid phone number with 7–15 digits."
            }

            if (email.isNotEmpty() && !isValidEmailAddress(email)) {
                errors["contactEmail"] = "Enter a valid email address."
            }
        }
        QrType.EMAIL -> {
            if (!isValidEmailAddress(input.emailAddress.trim())) errors["emailAddress"] = "Enter a valid email address."
            if (input.emailSubject.length > 200) errors["emailSubject"] = "Subject must be 200 characters or fewer."
            if (input.emailBody.toByteArray(Charsets.UTF_8).size > 1000) errors["emailBody"] = "Message must be 1,000 UTF-8 bytes or fewer."
        }
        QrType.PHONE -> if (!isValidPhoneNumber(input.phoneNumber.trim())) {
            errors["phoneNumber"] = "Enter a valid phone number with 7–15 digits."
        }
        QrType.SMS -> {
            if (!isValidPhoneNumber(input.smsNumber.trim())) errors["smsNumber"] = "Enter a valid phone number with 7–15 digits."
            if (input.smsMessage.toByteArray(Charsets.UTF_8).size > 1000) errors["smsMessage"] = "Message must be 1,000 UTF-8 bytes or fewer."
        }
    }
    return errors
}

fun isValidPhoneNumber(value: String): Boolean {
    if (!Regex("""^\+?[0-9][0-9\s().-]*$""").matches(value)) return false
    val digits = value.count { it.isDigit() }
    return digits in 7..15
}

fun isValidEmailAddress(value: String): Boolean {
    if (value.length > 254 || value.any { it.isWhitespace() }) return false
    val parts = value.split("@")
    if (parts.size != 2) return false
    val local = parts[0]
    val domain = parts[1]
    if (local.isEmpty() || local.length > 64 || local.startsWith(".") || local.endsWith(".") || ".." in local) return false
    if (!Regex("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+$").matches(local)) return false
    val labels = domain.split(".")
    if (labels.size < 2 || labels.any { label ->
        label.isEmpty() || label.length > 63 || label.startsWith("-") || label.endsWith("-") ||
            !label.all { it.isLetterOrDigit() || it == '-' }
    }) return false
    return labels.last().length >= 2
}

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
