package com.friedbrain.qrcraft

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QRCraftApp() }
    }
}

private val Ink = Color(0xFF090A12)
private val Panel = Color(0xFF151827)
private val Violet = Color(0xFF8B5CF6)
private val Muted = Color(0xFFA5A9BC)

@Composable
private fun QRCraftApp() {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(QrType.URL) }
    var text by remember { mutableStateOf("") }
    var wifiName by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var wifiSecurity by remember { mutableStateOf("WPA") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf("Choose a QR type and enter its details.") }
    var showScanner by remember { mutableStateOf(false) }
    var scanHistory by remember { mutableStateOf(loadScanHistory(context)) }
    val fieldErrors = validateQrInput(
        QrInput(
            type = selectedType,
            text = text,
            wifiName = wifiName,
            wifiPassword = wifiPassword,
            wifiSecurity = wifiSecurity,
            contactName = contactName,
            contactPhone = contactPhone,
            contactEmail = contactEmail
        )
    )
    val saveImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri: Uri? ->
        val bitmap = qrBitmap
        if (uri == null) {
            message = "Save cancelled."
        } else if (bitmap != null) {
            val saved = runCatching {
                val output = context.contentResolver.openOutputStream(uri) ?: error("Could not open destination.")
                output.use { if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) error("PNG encoding failed.") }
            }.isSuccess
            message = if (saved) "PNG saved successfully." else "PNG save failed."
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Violet,
        background = Ink,
        surface = Panel,
        onBackground = Color.White,
        onSurface = Color.White
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            if (showScanner) {
                QrScannerScreen(
                    onClose = { showScanner = false },
                    onScanned = { value ->
                        scanHistory = appendScanHistory(scanHistory, value)
                        saveScanHistory(context, scanHistory)
                    }
                )
            } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).background(Violet, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Q", fontSize = 27.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text("QRCraft", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("YOUR IDEAS. ONE SCAN.", fontSize = 10.sp, color = Muted, letterSpacing = 2.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { showScanner = true }, colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = Color.White)) { Text("Scan QR") }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Create a QR code", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Four formats. Private, fast and offline.", color = Muted, fontSize = 14.sp)
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("QR TYPE", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            QrType.entries.take(2).forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type; qrBitmap = null; message = "Enter the details, then generate." },
                                    label = { Text(type.label) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            QrType.entries.drop(2).forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type; qrBitmap = null; message = "Enter the details, then generate." },
                                    label = { Text(type.label) }
                                )
                            }
                        }

                        Text("CONTENT", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        when (selectedType) {
                            QrType.URL -> OutlinedTextField(
                                value = text, onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                placeholder = { Text("example.com") }, label = { Text("Website address") },
                                isError = text.isNotBlank() && normalizeWebUrl(text) == null,
                                supportingText = {
                                    if (text.isNotBlank() && normalizeWebUrl(text) == null) {
                                        Text("Enter a valid website, such as example.com")
                                    }
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            QrType.TEXT -> OutlinedTextField(
                                value = text, onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth(), minLines = 3,
                                placeholder = { Text("Write your message…") }, label = { Text("Text") },
                                isError = fieldErrors.containsKey("text"),
                                supportingText = { fieldErrors["text"]?.let { Text(it) } },
                                shape = RoundedCornerShape(14.dp)
                            )
                            QrType.WIFI -> {
                                OutlinedTextField(
                                    value = wifiName, onValueChange = { wifiName = it },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Wi-Fi network name (SSID)") },
                                    isError = wifiName.isNotBlank() && fieldErrors.containsKey("wifiName"),
                                    supportingText = { if (wifiName.isNotBlank()) fieldErrors["wifiName"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = wifiPassword, onValueChange = { wifiPassword = it },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Wi-Fi password") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    isError = wifiPassword.isNotEmpty() && fieldErrors.containsKey("wifiPassword"),
                                    supportingText = { if (wifiPassword.isNotEmpty() || wifiName.isNotBlank()) fieldErrors["wifiPassword"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Text("SECURITY", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("WPA", "WEP", "nopass").forEach { security ->
                                        FilterChip(
                                            selected = wifiSecurity == security,
                                            onClick = { wifiSecurity = security },
                                            label = { Text(if (security == "nopass") "Open" else security) }
                                        )
                                    }
                                }
                            }
                            QrType.CONTACT -> {
                                OutlinedTextField(
                                    value = contactName, onValueChange = { contactName = it },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Full name") },
                                    isError = contactName.isNotBlank() && fieldErrors.containsKey("contactName"),
                                    supportingText = { if (contactName.isNotBlank() || contactPhone.isNotBlank() || contactEmail.isNotBlank()) fieldErrors["contactName"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = contactPhone, onValueChange = { contactPhone = it },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Phone number") },
                                    isError = contactPhone.isNotBlank() && fieldErrors.containsKey("contactPhone"),
                                    supportingText = { if (contactPhone.isNotBlank() || (contactPhone.isBlank() && contactEmail.isBlank())) fieldErrors["contactPhone"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = contactEmail, onValueChange = { contactEmail = it },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Email address") },
                                    isError = contactEmail.isNotBlank() && fieldErrors.containsKey("contactEmail"),
                                    supportingText = { if (contactEmail.isNotBlank() || (contactPhone.isBlank() && contactEmail.isBlank())) fieldErrors["contactEmail"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Text("Enter a name and at least a phone number or email.", color = Muted, fontSize = 12.sp)
                            }
                        }

                        Button(
                            onClick = {
                                val payload = buildQrPayload(
                                    QrInput(
                                        type = selectedType,
                                        text = text,
                                        wifiName = wifiName,
                                        wifiPassword = wifiPassword,
                                        wifiSecurity = wifiSecurity,
                                        contactName = contactName,
                                        contactPhone = contactPhone,
                                        contactEmail = contactEmail
                                    )
                                )
                                if (payload == null) {
                                    qrBitmap = null
                                    message = fieldErrors.values.firstOrNull() ?: "Please check the entered details."
                                } else {
                                    val result = createQrBitmap(payload)
                                    qrBitmap = result
                                    message = if (result != null) "Your ${selectedType.label} QR code is ready." else "Couldn't generate this QR code."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = Color.White)
                        ) {
                            Text("Generate QR code", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PREVIEW", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Box(
                            modifier = Modifier.size(224.dp).background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (qrBitmap != null) {
                                Image(bitmap = qrBitmap!!.asImageBitmap(), contentDescription = "Generated QR code", modifier = Modifier.fillMaxSize())
                            } else {
                                Text("QR", color = Color(0xFF202033), fontSize = 48.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        Text(message, color = Muted, fontSize = 13.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { saveImageLauncher.launch("${sanitizeQrFileName("QRCraft-${selectedType.label}")}.png") },
                                enabled = qrBitmap != null,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Save PNG") }
                            Button(
                                onClick = {
                                    val bitmap = qrBitmap
                                    if (bitmap != null) {
                                        runCatching {
                                            val shareDir = File(context.cacheDir, "shared")
                                            if (!shareDir.exists() && !shareDir.mkdirs()) error("Could not create share cache.")
                                            val file = File(shareDir, "qrcraft-${System.currentTimeMillis()}.png")
                                            FileOutputStream(file).use { if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) error("PNG encoding failed.") }
                                            val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, contentUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share QR code"))
                                        }.onFailure { message = "QR sharing failed." }
                                    }
                                },
                                enabled = qrBitmap != null,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Share") }
                        }
                    }
                }

                if (scanHistory.isNotEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("RECENT SCANS", color = Violet, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.5.sp)
                            scanHistory.take(5).forEach { item ->
                                Text(item, color = Muted, fontSize = 12.sp, maxLines = 2)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("100% on-device generation", color = Muted, fontSize = 11.sp)
                    Text("QRCraft • v0.4", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
            }
            }
        }
    }
}

private fun createQrBitmap(content: String): Bitmap? {
    if (content.isBlank()) return null
    return runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 640, 640, hints)
        Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until matrix.width) {
                for (y in 0 until matrix.height) {
                    setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
        }
    }.getOrNull()
}
