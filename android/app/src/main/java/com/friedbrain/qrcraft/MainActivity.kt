package com.friedbrain.qrcraft

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    var input by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf("Your QR code will appear here.") }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Violet,
        background = Ink,
        surface = Panel,
        onBackground = Color.White,
        onSurface = Color.White
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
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
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Create a QR code", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Fast, private and works offline.", color = Muted, fontSize = 14.sp)
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("CONTENT", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it; message = "Ready when you are." },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            placeholder = { Text("Enter a website, message or any text…", color = Muted) },
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                val result = createQrBitmap(input.trim())
                                if (result != null) {
                                    qrBitmap = result
                                    message = "QR code generated on this device."
                                } else {
                                    qrBitmap = null
                                    message = if (input.isBlank()) "Enter some content first." else "Couldn't generate this QR code."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet)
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
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("100% on-device generation", color = Muted, fontSize = 11.sp)
                    Text("QRCraft • v1.0", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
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
