package com.friedbrain.qrcraft

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QrHomeScreen(
    recentEntries: List<QrGalleryEntry>,
    imageFor: (QrGalleryEntry) -> Bitmap?,
    onCreate: () -> Unit,
    onScan: () -> Unit,
    onGallery: () -> Unit,
    onOpenRecent: (QrGalleryEntry) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.qrcraft_brand_logo),
                contentDescription = "QRCraft",
                modifier = Modifier.size(84.dp).shadow(10.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp))
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Your QR universe.", color = QrGlassTheme.text, fontSize = 30.sp)
            Text("Create something worth sharing.", color = QrGlassTheme.muted, fontSize = 15.sp)
        }
        QrGlassPanel(modifier = Modifier.fillMaxWidth()) {
            Text("CREATE SOMETHING", color = QrGlassTheme.accent, fontSize = 11.sp)
            Text("Turn links, notes, Wi-Fi and contacts into beautiful QR codes.", color = QrGlassTheme.text, fontSize = 16.sp)
            QrBrandButton(text = "Create a QR code", onClick = onCreate, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = onScan,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = QrGlassTheme.surfaceRaised, contentColor = QrGlassTheme.text),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Scan a QR code") }
        }
        QrGlassPanel(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("MY GALLERY", color = QrGlassTheme.accent, fontSize = 11.sp)
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                androidx.compose.material3.TextButton(onClick = onGallery) { Text("View all") }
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
                        imageFor(entry)?.let { bitmap ->
                            Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(56.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, color = QrGlassTheme.text, fontSize = 14.sp)
                            Text(entry.type.label, color = QrGlassTheme.muted, fontSize = 11.sp)
                        }
                        androidx.compose.material3.TextButton(onClick = { onOpenRecent(entry) }) { Text("Open") }
                    }
                }
            }
        }
        Text("100% on-device • Private by design", color = QrGlassTheme.muted, fontSize = 12.sp)
    }
}
