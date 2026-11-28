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

enum class QrExportSize(val pixels: Int) {
    STANDARD(1024),
    HIGH(1536),
    ULTRA(2048)
}

/** Returns true for modules inside one of the three 7x7 QR finder patterns. */
fun isFinderPatternModule(x: Int, y: Int, matrixSize: Int): Boolean {
    if (matrixSize < 7 || x !in 0 until matrixSize || y !in 0 until matrixSize) return false
    val inTopLeft = x < 7 && y < 7
    val inTopRight = x >= matrixSize - 7 && y < 7
    val inBottomLeft = x < 7 && y >= matrixSize - 7
    return inTopLeft || inTopRight || inBottomLeft
}

/** Corner radius for rounded-square QR modules, deliberately below half the module size. */
fun qrModuleCornerRadius(moduleSize: Float): Float = moduleSize * 0.22f

/** Radius used by circular QR modules. */
fun qrModuleDotRadius(moduleSize: Float): Float = moduleSize * 0.40f

/** Small inset keeps rounded-square modules visually separate without turning them into dots. */
fun qrModuleInset(moduleSize: Float): Float = moduleSize * 0.04f
