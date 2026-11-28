package com.friedbrain.qrcraft

enum class QrModuleStyle(val label: String) {
    SQUARE("Square"),
    ROUNDED("Rounded"),
    DOTS("Dots")
}

data class QrColorPreset(
    val name: String,
    val foreground: Int,
    val background: Int
)

val qrColorPresets = listOf(
    QrColorPreset("Classic", 0xFF000000.toInt(), 0xFFFFFFFF.toInt()),
    QrColorPreset("Violet", 0xFF4C1D95.toInt(), 0xFFF5F0FF.toInt()),
    QrColorPreset("Ocean", 0xFF123B66.toInt(), 0xFFEAF6FF.toInt()),
    QrColorPreset("Forest", 0xFF14532D.toInt(), 0xFFEAF7EE.toInt())
)

fun isHighContrastQrPalette(preset: QrColorPreset): Boolean {
    fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
    val foreground = luminance(preset.foreground)
    val background = luminance(preset.background)
    val lighter = maxOf(foreground, background)
    val darker = minOf(foreground, background)
    return (lighter + 0.05) / (darker + 0.05) >= 4.5 && background > foreground
}
