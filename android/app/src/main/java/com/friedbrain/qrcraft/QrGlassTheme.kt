package com.friedbrain.qrcraft

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object QrGlassTheme {
    val background = Color(0xFF080914)
    val surface = Color(0xB81A1B30)
    val surfaceRaised = Color(0xD322243B)
    val violet = Color(0xFF9560FF)
    val blue = Color(0xFF287BFF)
    val magenta = Color(0xFFDA43E8)
    val text = Color(0xFFF8F7FF)
    val muted = Color(0xFFA9ADC3)
    val border = Color(0x44D9D5FF)
    val brandGradient = Brush.linearGradient(listOf(violet, blue, magenta))
    val glassGradient = Brush.linearGradient(
        listOf(Color(0xD12A2444), Color(0xB8172036), Color(0xA51D1630))
    )
}

enum class QrDestination(val label: String, val symbol: String) {
    HOME("Home", "⌂"),
    CREATE("Create", "＋"),
    GALLERY("Gallery", "▦")
}

@Composable
fun QrGlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(QrGlassTheme.glassGradient)
            .border(1.dp, QrGlassTheme.border, RoundedCornerShape(26.dp)),
        color = QrGlassTheme.surface,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 5.dp,
        shadowElevation = 8.dp
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun QrBrandButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) QrGlassTheme.brandGradient else Brush.linearGradient(listOf(Color.DarkGray, Color.Gray))),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.DarkGray,
            disabledContentColor = QrGlassTheme.muted
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 2.dp)
    ) { Text(text) }
}

@Composable
fun QrBottomNavigation(
    selected: QrDestination,
    onSelect: (QrDestination) -> Unit
) {
    NavigationBar(
        containerColor = Color(0xF0121424),
        contentColor = QrGlassTheme.text,
        tonalElevation = 0.dp
    ) {
        QrDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = selected == destination,
                onClick = { onSelect(destination) },
                icon = { Text(destination.symbol, style = MaterialTheme.typography.titleLarge) },
                label = { Text(destination.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = QrGlassTheme.violet,
                    indicatorColor = Color(0x553D2B70),
                    unselectedIconColor = QrGlassTheme.muted,
                    unselectedTextColor = QrGlassTheme.muted
                )
            )
        }
    }
}
