package com.friedbrain.qrcraft

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

@Composable
fun QrGalleryScreen(
    entries: List<QrGalleryEntry>,
    imageFor: suspend (QrGalleryEntry) -> Bitmap?,
    onOpen: (QrGalleryEntry) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<QrGalleryEntry?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<QrGalleryEntry?>(null) }
    val filtered = remember(entries, query) { filterQrGalleryEntries(entries, query) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("My QR Gallery", color = QrGlassTheme.text, fontSize = 28.sp)
            Text("Your designs, stored privately on this device.", color = QrGlassTheme.muted, fontSize = 13.sp)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search designs") },
            placeholder = { Text("Name, type or content") },
            shape = RoundedCornerShape(16.dp)
        )
        if (entries.isEmpty()) {
            QrGlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text("▦", color = QrGlassTheme.accent, fontSize = 36.sp)
                Text("Your gallery is waiting", color = QrGlassTheme.text, fontSize = 20.sp)
                Text("Generate a QR code and choose Save to Gallery. Your designs never leave this device.", color = QrGlassTheme.muted, fontSize = 13.sp)
            }
        } else if (filtered.isEmpty()) {
            QrGlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text("No matching designs", color = QrGlassTheme.text, fontSize = 18.sp)
                Text("Try another name, QR type or search term.", color = QrGlassTheme.muted, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    QrGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = entry.id, key2 = entry.updatedAt) {
                                value = withContext(Dispatchers.IO) { imageFor(entry) }
                            }
                            if (thumbnail != null) {
                                Image(
                                    bitmap = thumbnail!!.asImageBitmap(),
                                    contentDescription = "QR thumbnail for ${entry.title}",
                                    modifier = Modifier.size(88.dp)
                                )
                            } else {
                                QrGlassPanel(modifier = Modifier.size(88.dp)) {
                                    Text("QR", color = QrGlassTheme.accent, fontSize = 24.sp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(entry.title, color = QrGlassTheme.text, fontSize = 17.sp)
                                Text(entry.type.label, color = QrGlassTheme.accent, fontSize = 12.sp)
                                Text(
                                    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(entry.createdAt)),
                                    color = QrGlassTheme.muted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpen(entry) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = QrGlassTheme.violet),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Open") }
                            TextButton(onClick = { renameTarget = entry; renameText = entry.title }) { Text("Rename") }
                            TextButton(onClick = { deleteTarget = entry }) { Text("Delete", color = Color(0xFFCE4B56)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.size(2.dp))
    }

    renameTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename QR design") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(40) },
                    singleLine = true,
                    label = { Text("Design name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(entry.id, renameText)
                    renameTarget = null
                }, enabled = renameText.trim().isNotEmpty()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete this QR design?") },
            text = { Text("${entry.title} and its saved PNG will be removed from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(entry.id)
                    deleteTarget = null
                }) { Text("Delete", color = Color(0xFFCE4B56)) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}
