package com.friedbrain.qrcraft

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QrHomeScreen(
    recentEntries: List<QrGalleryEntry>,
    imageFor: suspend (QrGalleryEntry) -> Bitmap?,
    onCreate: () -> Unit,
    onScan: () -> Unit,
    onGallery: () -> Unit,
    statusMessage: String = "",
    onOpenRecent: (QrGalleryEntry) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (statusMessage.isNotBlank()) {
            Text(statusMessage, color = QrGlassTheme.muted, fontSize = 13.sp)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.qrcraft_brand_logo),
                contentDescription = "QRCraft logo",
                modifier = Modifier
                    .size(42.dp)
                    .shadow(5.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
            )
            Text(
                "QRCraft",
                color = QrGlassTheme.text,
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp
            )
        }
        QrGlassPanel(modifier = Modifier.fillMaxWidth()) {
            Text("CREATE SOMETHING", color = QrGlassTheme.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Text(
                "Turn links, notes, Wi-Fi and contacts into beautiful QR codes.",
                color = QrGlassTheme.text,
                fontSize = 16.sp,
                lineHeight = 23.sp
            )
            QrBrandButton(
                text = "Create a QR code",
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth().height(54.dp)
            )
            Button(
                onClick = onScan,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QrGlassTheme.surfaceRaised,
                    contentColor = QrGlassTheme.text
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 1.dp)
            ) { Text("Scan a QR code", fontWeight = FontWeight.Medium) }
        }
        QrGlassPanel(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("MY GALLERY", color = QrGlassTheme.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                androidx.compose.material3.TextButton(onClick = onGallery) {
                    Text("View all", color = QrGlassTheme.accent)
                }
            }
            if (recentEntries.isEmpty()) {
                Text("Your saved designs will appear here.", color = QrGlassTheme.muted, fontSize = 13.sp)
            } else {
                recentEntries.take(2).forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = entry.id, key2 = entry.updatedAt) {
                            value = withContext(Dispatchers.IO) { imageFor(entry) }
                        }
                        thumbnail?.let { bitmap ->
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, color = QrGlassTheme.text, fontSize = 14.sp)
                            Text(entry.type.label, color = QrGlassTheme.muted, fontSize = 11.sp)
                        }
                        androidx.compose.material3.TextButton(onClick = { onOpenRecent(entry) }) {
                            Text("Open", color = QrGlassTheme.accent)
                        }
                    }
                }
            }
        }
        Text("100% on-device • Private by design", color = QrGlassTheme.muted, fontSize = 12.sp)
    }
}
