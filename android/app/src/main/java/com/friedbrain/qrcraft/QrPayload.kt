package com.friedbrain.qrcraft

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
        QrType.URL -> {
            val value = input.text.trim()
            if (value.isEmpty()) null
            else if (value.startsWith("https://", true) || value.startsWith("http://", true)) value
            else "https://$value"
        }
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
