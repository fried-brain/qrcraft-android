package com.friedbrain.qrcraft

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object QrGlassTheme {
    val background = Color(0xFFECEEF3)
    val surface = Color(0xBFFFFFFF)
    val surfaceRaised = Color(0xE6FFFFFF)
    val accent = Color(0xFFFF8500)
    val violet = accent
    val blue = Color(0xFF79BCEB)
    val magenta = Color(0xFFD7A6D2)
    val text = Color(0xFF202127)
    val muted = Color(0xFF858791)
    val border = Color(0xD9FFFFFF)
    val backgroundGradient = Brush.linearGradient(
        colors = listOf(Color(0xFFF8F8FA), Color(0xFFE6E8EF), Color(0xFFF4F4F6))
    )
    val brandGradient = Brush.linearGradient(listOf(accent, Color(0xFFFFA326)))
    val glassGradient = Brush.linearGradient(
        listOf(Color(0xDFFFFFFF), Color(0xAFFFFFFF), Color(0xBFE7E9F0))
    )
}

enum class QrDestination(val label: String, val symbol: String) {
    HOME("Home", "⌂"),
    CREATE("Create", "▦"),
    GALLERY("Gallery", "▤")
}

@Composable
fun QrGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.background(QrGlassTheme.backgroundGradient)) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(340.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x5599A7D0), Color(0x2299A7D0), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(380.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x44B3A0D1), Color(0x1AB3A0D1), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(190.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0x33A6C7E5), Color.Transparent)),
                    CircleShape
                )
        )
        content()
    }
}

@Composable
fun QrGlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .border(1.dp, QrGlassTheme.border, RoundedCornerShape(26.dp)),
        color = QrGlassTheme.surface,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 0.dp,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .background(QrGlassTheme.glassGradient)
                .padding(18.dp),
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
        modifier = modifier,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = QrGlassTheme.accent,
            contentColor = Color.White,
            disabledContainerColor = Color(0xFFCACBD1),
            disabledContentColor = QrGlassTheme.muted
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp
        )
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun QrBottomNavigation(
    selected: QrDestination,
    onSelect: (QrDestination) -> Unit
) {
    val animatedIndex by animateFloatAsState(
        targetValue = selected.ordinal.toFloat(),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 260f),
        label = "bottom-navigation-indicator"
    )

    // Restore the floating glass capsule. The area around it stays transparent:
    // no full-width grey strip or extra background panel behind the navigation.
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp, vertical = 8.dp)
            .border(1.dp, Color(0xE6FFFFFF), CircleShape),
        color = Color(0xDFFFFFFF),
        shape = CircleShape,
        shadowElevation = 18.dp,
        tonalElevation = 0.dp
    ) {
        BoxWithConstraints(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
            val itemWidth = maxWidth / QrDestination.entries.size
            Box(
                modifier = Modifier
                    .offset(x = itemWidth * animatedIndex)
                    .width(itemWidth)
                    .height(74.dp)
                    .background(QrGlassTheme.accent, CircleShape)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QrDestination.entries.forEach { destination ->
                    val active = selected == destination
                    val iconColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (active) Color.White else QrGlassTheme.text,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                        label = "navigation-icon-color"
                    )
                    val labelColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (active) Color.White else QrGlassTheme.muted,
                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                        label = "navigation-label-color"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .selectable(selected = active, role = Role.Tab, onClick = { onSelect(destination) })
                            .semantics { contentDescription = destination.label }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            destination.symbol,
                            color = iconColor,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            destination.label,
                            color = labelColor,
                            fontSize = 9.sp,
                            lineHeight = 10.sp
                        )
                    }
                }
            }
        }
    }
}
