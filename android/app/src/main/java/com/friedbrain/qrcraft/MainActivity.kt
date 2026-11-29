package com.friedbrain.qrcraft

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent { QRCraftApp() }
    }
}

private val Ink = QrGlassTheme.background
private val Panel = QrGlassTheme.surface
private val Violet = QrGlassTheme.violet
private val Muted = QrGlassTheme.muted

@Composable
private fun QRCraftApp() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val galleryCrypto = remember { AndroidKeystoreQrGalleryCrypto() }
    val galleryRepository = remember {
        QrGalleryRepository(
            File(context.filesDir, "qr_gallery"),
            SharedPreferencesQrGalleryMetadataStore(context, galleryCrypto),
            galleryCrypto
        )
    }
    val galleryThumbnailCache = remember {
        object : LruCache<String, Bitmap>(4 * 1024) {
            override fun sizeOf(key: String, value: Bitmap): Int =
                (value.byteCount / 1024).coerceAtLeast(1)
        }
    }
    var galleryEntries by remember { mutableStateOf(galleryRepository.list()) }
    // Serialize every gallery mutation with its corresponding UI refresh so an older
    // snapshot can never overwrite a newer rename, delete, or save result.
    val galleryUiMutex = remember { Mutex() }
    suspend fun refreshGalleryEntriesSerialized() {
        galleryUiMutex.withLock {
            galleryEntries = withContext(Dispatchers.IO) { galleryRepository.list() }
        }
    }
    var selectedDestination by remember { mutableStateOf(QrDestination.HOME) }
    var generatedPayload by remember { mutableStateOf<String?>(null) }
    var showWifiSaveConfirmation by remember { mutableStateOf(false) }
    var isSavingToGallery by remember { mutableStateOf(false) }
    var galleryStatus by remember { mutableStateOf("") }
    var homeStatusMessage by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(QrType.URL) }
    var text by remember { mutableStateOf("") }
    var wifiName by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var wifiSecurity by remember { mutableStateOf("WPA") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var emailAddress by remember { mutableStateOf("") }
    var emailSubject by remember { mutableStateOf("") }
    var emailBody by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var smsNumber by remember { mutableStateOf("") }
    var smsMessage by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf("Choose a QR type and enter its details.") }
    var showScanner by remember { mutableStateOf(false) }
    var scanHistory by remember { mutableStateOf(loadScanHistory(context)) }
    var splashVisible by remember { mutableStateOf(true) }
    var selectedPaletteIndex by remember { mutableStateOf(0) }
    var selectedModuleStyle by remember { mutableStateOf(QrModuleStyle.SQUARE) }
    var includeLogo by remember { mutableStateOf(true) }
    var customLogoFile by remember {
        mutableStateOf(File(context.filesDir, "custom_qr_logo.png").takeIf { it.exists() })
    }
    var exportSize by remember { mutableStateOf(1024) }
    LaunchedEffect(Unit) {
        // Remove only editor-owned temporary copies left by a previous process.
        context.filesDir.listFiles { file -> file.name.startsWith("qrcraft_editor_logo_") }?.forEach { it.delete() }
        delay(1200)
        splashVisible = false
    }
    val fieldErrors = validateQrInput(
        QrInput(
            type = selectedType,
            text = text,
            wifiName = wifiName,
            wifiPassword = wifiPassword,
            wifiSecurity = wifiSecurity,
            contactName = contactName,
            contactPhone = contactPhone,
            contactEmail = contactEmail,
            emailAddress = emailAddress,
            emailSubject = emailSubject,
            emailBody = emailBody,
            phoneNumber = phoneNumber,
            smsNumber = smsNumber,
            smsMessage = smsMessage
        )
    )
    val logoImportLock = remember { Mutex() }
    fun openSavedDesign(entry: QrGalleryEntry, restored: RestoredGalleryDesign, onFailure: (String) -> Unit) {
        val logoCopy = runCatching { galleryRepository.loadLogoBytes(entry)?.let { createEditorLogoWorkingCopy(it, context.filesDir) } }
        if (logoCopy.isFailure) {
            onFailure(logoCopy.exceptionOrNull()?.message ?: "Could not restore the saved logo.")
            return
        }
        selectedType = restored.type
        text = restored.text
        wifiName = restored.wifiName
        wifiPassword = restored.wifiPassword
        wifiSecurity = restored.wifiSecurity
        contactName = restored.contactName
        contactPhone = restored.contactPhone
        contactEmail = restored.contactEmail
        val actionFields = restoreActionQrFields(entry.type, entry.payload)
        emailAddress = actionFields.emailAddress
        emailSubject = actionFields.emailSubject
        emailBody = actionFields.emailBody
        phoneNumber = actionFields.phoneNumber
        smsNumber = actionFields.smsNumber
        smsMessage = actionFields.smsMessage
        selectedPaletteIndex = entry.paletteIndex
        selectedModuleStyle = entry.moduleStyle
        exportSize = entry.exportSize
        includeLogo = entry.includeLogo
        customLogoFile?.takeIf { it.name.startsWith("qrcraft_editor_logo_") }?.delete()
        customLogoFile = logoCopy.getOrNull()
        generatedPayload = entry.payload
        qrBitmap = restored.bitmap
        message = "Restored from My Gallery."
        selectedDestination = QrDestination.CREATE
    }
    val logoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val resolver = context.contentResolver
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Could not read that image." }
                        val maxDimension = 512
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDimension) sample *= 2
                        val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
                        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                            ?: error("Could not decode that image.")
                        // Each picker operation owns its staging files, so overlapping imports
                        // cannot overwrite or rename another import's temporary image.
                        val tempFile = File.createTempFile("custom_qr_logo_", ".tmp", context.filesDir)
                        val backupFile = File.createTempFile("custom_qr_logo_backup_", ".bak", context.filesDir)
                        val targetFile = File(context.filesDir, "custom_qr_logo.png")
                        try {
                            FileOutputStream(tempFile).use { output ->
                                check(decoded.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Could not encode that logo." }
                                output.flush()
                                output.fd.sync()
                            }
                            // Serialize only the shared-file replacement, not image decoding.
                            logoImportLock.withLock {
                                backupFile.delete()
                                if (targetFile.exists()) {
                                    check(targetFile.renameTo(backupFile)) { "Could not preserve the current logo." }
                                }
                                val moved = tempFile.renameTo(targetFile)
                                if (!moved && backupFile.exists()) backupFile.renameTo(targetFile)
                                check(moved) { "Could not save that logo." }
                                backupFile.delete()
                            }
                        } finally {
                            decoded.recycle()
                            tempFile.delete()
                            backupFile.delete()
                        }
                        targetFile
                    }
                }
                result.onSuccess { file ->
                    customLogoFile?.takeIf { it.name.startsWith("qrcraft_editor_logo_") }?.delete()
                    customLogoFile = file
                    qrBitmap = null
                    message = "Your logo is ready. Generate again to apply it."
                }.onFailure { message = it.message ?: "Could not use that image." }
            }
        }
    }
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

    MaterialTheme(colorScheme = lightColorScheme(
        primary = QrGlassTheme.accent,
        secondary = QrGlassTheme.blue,
        background = Ink,
        surface = Color.White,
        onBackground = QrGlassTheme.text,
        onSurface = QrGlassTheme.text
    )) {
        QrGlassBackdrop(modifier = Modifier.fillMaxSize()) {
            if (splashVisible) {
                Image(
                    painter = painterResource(R.drawable.qrcraft_starting_screen),
                    contentDescription = "QRCraft starting screen",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else if (showScanner) {
                QrScannerScreen(
                    onClose = { showScanner = false },
                    onScanned = { value ->
                        scanHistory = appendScanHistory(scanHistory, value)
                        saveScanHistory(context, scanHistory)
                    }
                )
            } else {
                Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = selectedDestination,
                            transitionSpec = {
                                val movingForward = targetState.ordinal > initialState.ordinal
                                (fadeIn(animationSpec = tween(360, delayMillis = 35, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 280f),
                                        initialOffsetX = { width -> if (movingForward) width / 7 else -width / 7 }
                                    )) togetherWith
                                    (fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(
                                            animationSpec = spring(dampingRatio = 0.9f, stiffness = 320f),
                                            targetOffsetX = { width -> if (movingForward) -width / 9 else width / 9 }
                                        ))
                            },
                            label = "qrcraft-screen-transition"
                        ) { destination ->
                        when (destination) {
                            QrDestination.HOME -> Column(
                                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 22.dp, top = 22.dp, end = 22.dp, bottom = 112.dp)
                            ) {
                                QrHomeScreen(
                                    recentEntries = galleryEntries,
                                    imageFor = { entry ->
                                        val key = "${entry.id}:${entry.updatedAt}"
                                        galleryThumbnailCache.get(key) ?: galleryRepository.loadPng(entry)
                                            ?.let(::decodeQrThumbnail)
                                            ?.also { galleryThumbnailCache.put(key, it) }
                                    },
                                    onCreate = { selectedDestination = QrDestination.CREATE },
                                    onScan = { showScanner = true },
                                    onGallery = { selectedDestination = QrDestination.GALLERY },
                                    statusMessage = homeStatusMessage,
                                    onOpenRecent = { entry ->
                                        val restored = restoreGalleryEntry(entry, galleryRepository)
                                        if (restored == null) {
                                            message = "This saved QR image is missing or damaged."
                                            homeStatusMessage = message
                                        } else {
                                            openSavedDesign(entry, restored) { error ->
                                                message = error
                                                homeStatusMessage = error
                                            }
                                            if (selectedDestination == QrDestination.CREATE) homeStatusMessage = ""
                                        }
                                    }
                                )
                            }
                            QrDestination.GALLERY -> Column(modifier = Modifier.fillMaxSize()) {
                                if (galleryStatus.isNotBlank()) {
                                    Text(galleryStatus, color = Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                                }
                                QrGalleryScreen(
                                    entries = galleryEntries,
                                    imageFor = { entry ->
                                        galleryRepository.loadPng(entry)?.let(::decodeQrThumbnail)
                                    },
                                    onOpen = { entry ->
                                        val restored = restoreGalleryEntry(entry, galleryRepository)
                                        if (restored == null) {
                                            galleryStatus = "This saved QR image is missing or damaged."
                                        } else {
                                            openSavedDesign(entry, restored) { error -> galleryStatus = error }
                                        }
                                    },
                                    onRename = { id, title ->
                                        coroutineScope.launch {
                                            galleryStatus = "Renaming design…"
                                            galleryUiMutex.withLock {
                                                val (result, refreshedEntries) = withContext(Dispatchers.IO) {
                                                    val mutation = runCatching { galleryRepository.rename(id, title) }
                                                    val refreshed = runCatching { galleryRepository.list() }
                                                    mutation to refreshed
                                                }
                                                refreshedEntries.onSuccess { galleryEntries = it }
                                                result.onSuccess {
                                                    galleryStatus = if (it != null) "Design renamed." else "Design not found."
                                                }.onFailure {
                                                    galleryStatus = it.message ?: "Rename failed."
                                                }
                                                if (refreshedEntries.isFailure && result.isSuccess) {
                                                    galleryStatus = refreshedEntries.exceptionOrNull()?.message ?: "Could not refresh the gallery."
                                                }
                                            }
                                        }
                                    },
                                    onDelete = { id ->
                                        coroutineScope.launch {
                                            galleryStatus = "Deleting design…"
                                            galleryUiMutex.withLock {
                                                val (result, refreshedEntries) = withContext(Dispatchers.IO) {
                                                    val mutation = runCatching { galleryRepository.delete(id) }
                                                    val refreshed = runCatching { galleryRepository.list() }
                                                    mutation to refreshed
                                                }
                                                refreshedEntries.onSuccess { galleryEntries = it }
                                                result.onSuccess {
                                                    galleryStatus = if (it) "Design deleted from this device." else "Design not found."
                                                }.onFailure {
                                                    galleryStatus = it.message ?: "Delete failed."
                                                }
                                                if (refreshedEntries.isFailure && result.isSuccess) {
                                                    galleryStatus = refreshedEntries.exceptionOrNull()?.message ?: "Could not refresh the gallery."
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            QrDestination.CREATE -> Column(
                                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 22.dp, top = 22.dp, end = 22.dp, bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.qrcraft_brand_logo),
                        contentDescription = "QRCraft brand logo",
                        modifier = Modifier.size(40.dp),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        "QRCraft",
                        color = QrGlassTheme.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { showScanner = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = Color.White),
                        shape = RoundedCornerShape(18.dp)
                    ) { Text("Scan QR", fontWeight = FontWeight.SemiBold) }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Create a QR code", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Four formats. Private, fast and offline.", color = Muted, fontSize = 14.sp)
                }

                Card(modifier = Modifier.fillMaxWidth().border(1.dp, QrGlassTheme.border, RoundedCornerShape(22.dp)), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("QR TYPE", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            QrType.entries.take(2).forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type; qrBitmap = null; generatedPayload = null; message = "Enter the details, then generate." },
                                    label = { Text(type.label) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            QrType.entries.drop(2).forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type; qrBitmap = null; generatedPayload = null; message = "Enter the details, then generate." },
                                    label = { Text(type.label) }
                                )
                            }
                            QrType.EMAIL -> {
                                OutlinedTextField(value = emailAddress, onValueChange = { emailAddress = it; qrBitmap = null; generatedPayload = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Recipient email") }, isError = emailAddress.isNotBlank() && fieldErrors.containsKey("emailAddress"), supportingText = { fieldErrors["emailAddress"]?.let { Text(it) } }, shape = RoundedCornerShape(14.dp))
                                OutlinedTextField(value = emailSubject, onValueChange = { emailSubject = it; qrBitmap = null; generatedPayload = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Subject (optional)") }, isError = fieldErrors.containsKey("emailSubject"), supportingText = { fieldErrors["emailSubject"]?.let { Text(it) } }, shape = RoundedCornerShape(14.dp))
                                OutlinedTextField(value = emailBody, onValueChange = { emailBody = it; qrBitmap = null; generatedPayload = null }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("Message (optional)") }, isError = fieldErrors.containsKey("emailBody"), supportingText = { fieldErrors["emailBody"]?.let { Text(it) } }, shape = RoundedCornerShape(14.dp))
                            }
                            QrType.PHONE -> OutlinedTextField(value = phoneNumber, onValueChange = { phoneNumber = it; qrBitmap = null; generatedPayload = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Phone number") }, isError = phoneNumber.isNotBlank() && fieldErrors.containsKey("phoneNumber"), supportingText = { fieldErrors["phoneNumber"]?.let { Text(it) } }, shape = RoundedCornerShape(14.dp))
                            QrType.SMS -> {
                                OutlinedTextField(value = smsNumber, onValueChange = { smsNumber = it; qrBitmap = null; generatedPayload = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Phone number") }, isError = smsNumber.isNotBlank() && fieldErrors.containsKey("smsNumber"), supportingText = { fieldErrors["smsNumber"]?.let { Text(it) } }, shape = RoundedCornerShape(14.dp))
                                OutlinedTextField(value = smsMessage, onValueChange = { smsMessage = it; qrBitmap = null; generatedPayload = null }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("SMS message (optional)") }, isError = fieldErrors.containsKey("smsMessage"), supportingText = { fieldErrors["smsMessage"]?.let { Text(it) } }, shape = RoundedCornerShape(14.dp))
                            }
                        }

                        Text("CONTENT", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        when (selectedType) {
                            QrType.URL -> OutlinedTextField(
                                value = text, onValueChange = { text = it; qrBitmap = null; generatedPayload = null },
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
                                value = text, onValueChange = { text = it; qrBitmap = null; generatedPayload = null },
                                modifier = Modifier.fillMaxWidth(), minLines = 3,
                                placeholder = { Text("Write your message…") }, label = { Text("Text") },
                                isError = fieldErrors.containsKey("text"),
                                supportingText = { fieldErrors["text"]?.let { Text(it) } },
                                shape = RoundedCornerShape(14.dp)
                            )
                            QrType.WIFI -> {
                                OutlinedTextField(
                                    value = wifiName, onValueChange = { wifiName = it; qrBitmap = null; generatedPayload = null },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Wi-Fi network name (SSID)") },
                                    isError = wifiName.isNotBlank() && fieldErrors.containsKey("wifiName"),
                                    supportingText = { if (wifiName.isNotBlank()) fieldErrors["wifiName"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = wifiPassword, onValueChange = { wifiPassword = it; qrBitmap = null; generatedPayload = null },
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
                                            onClick = { wifiSecurity = security; qrBitmap = null; generatedPayload = null },
                                            label = { Text(if (security == "nopass") "Open" else security) }
                                        )
                                    }
                                }
                            }
                            QrType.CONTACT -> {
                                OutlinedTextField(
                                    value = contactName, onValueChange = { contactName = it; qrBitmap = null; generatedPayload = null },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Full name") },
                                    isError = contactName.isNotBlank() && fieldErrors.containsKey("contactName"),
                                    supportingText = { if (contactName.isNotBlank() || contactPhone.isNotBlank() || contactEmail.isNotBlank()) fieldErrors["contactName"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = contactPhone, onValueChange = { contactPhone = it; qrBitmap = null; generatedPayload = null },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Phone number") },
                                    isError = contactPhone.isNotBlank() && fieldErrors.containsKey("contactPhone"),
                                    supportingText = { if (contactPhone.isNotBlank() || (contactPhone.isBlank() && contactEmail.isBlank())) fieldErrors["contactPhone"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = contactEmail, onValueChange = { contactEmail = it; qrBitmap = null; generatedPayload = null },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("Email address") },
                                    isError = contactEmail.isNotBlank() && fieldErrors.containsKey("contactEmail"),
                                    supportingText = { if (contactEmail.isNotBlank() || (contactPhone.isBlank() && contactEmail.isBlank())) fieldErrors["contactEmail"]?.let { Text(it) } },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Text("Enter a name and at least a phone number or email.", color = Muted, fontSize = 12.sp)
                            }
                        }

                Card(modifier = Modifier.fillMaxWidth().border(1.dp, QrGlassTheme.border, RoundedCornerShape(22.dp)), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("CUSTOMIZE QR", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("COLOUR PALETTE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 1).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(row * 2, row * 2 + 1).forEach { index ->
                                        val preset = qrColorPresets[index]
                                        FilterChip(
                                            modifier = Modifier.weight(1f),
                                            selected = selectedPaletteIndex == index,
                                            onClick = { selectedPaletteIndex = index; qrBitmap = null },
                                            label = {
                                                Text(
                                                    preset.name,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Text("MODULE STYLE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            QrModuleStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = selectedModuleStyle == style,
                                    onClick = { selectedModuleStyle = style; qrBitmap = null },
                                    label = { Text(style.label) }
                                )
                            }
                        }
                        Text("EXPORT QUALITY", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(640, 1024, 1600).forEach { resolution ->
                                FilterChip(
                                    selected = exportSize == resolution,
                                    onClick = { exportSize = resolution; qrBitmap = null },
                                    label = { Text(resolution.toString() + "px") }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = includeLogo, onCheckedChange = { includeLogo = it; qrBitmap = null })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (customLogoFile == null) "Add QRCraft logo" else "Add your logo", color = QrGlassTheme.text)
                                Text("A clean centre mark with high error correction", color = Muted, fontSize = 11.sp)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { logoPickerLauncher.launch("image/*") }) {
                                Text(if (customLogoFile == null) "Choose my image" else "Change image", color = QrGlassTheme.accent)
                            }
                            if (customLogoFile != null) {
                                TextButton(onClick = {
                                    customLogoFile?.takeIf { it.name.startsWith("qrcraft_editor_logo_") || it.name == "custom_qr_logo.png" }?.delete()
                                    customLogoFile = null
                                    qrBitmap = null
                                    message = "Using the default QRCraft logo."
                                }) {
                                    Text("Use QRCraft logo", color = Muted)
                                }
                            }
                        }
                        Text("Your image stays on this device. Generate again to apply changes. Keep the QR on a light background for reliable scanning.", color = Muted, fontSize = 11.sp)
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
                                        contactEmail = contactEmail,
                                        emailAddress = emailAddress,
                                        emailSubject = emailSubject,
                                        emailBody = emailBody,
                                        phoneNumber = phoneNumber,
                                        smsNumber = smsNumber,
                                        smsMessage = smsMessage
                                    )
                                )
                                if (payload == null) {
                                    qrBitmap = null
                                    generatedPayload = null
                                    message = fieldErrors.values.firstOrNull() ?: "Please check the entered details."
                                } else {
                                    val palette = qrColorPresets[selectedPaletteIndex]
                                    val result = createQrBitmap(
                                        content = payload,
                                        foregroundColor = palette.foreground,
                                        backgroundColor = palette.background,
                                        moduleStyle = selectedModuleStyle,
                                        size = exportSize,
                                        addLogo = includeLogo,
                                        context = context,
                                        customLogoFile = customLogoFile
                                    )
                                    qrBitmap = result
                                    generatedPayload = if (result != null) payload else null
                                    message = if (result != null) "Your ${selectedType.label} QR code is ready." else "Couldn't generate this QR code."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp).background(QrGlassTheme.brandGradient, RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White)
                        ) {
                            Text("Generate QR code", fontWeight = FontWeight.Bold)
                        }
                    }
                }



                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, QrGlassTheme.border, RoundedCornerShape(22.dp)),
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
                            modifier = Modifier.size(224.dp).background(Color(qrColorPresets[selectedPaletteIndex].background), RoundedCornerShape(16.dp)).padding(12.dp),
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
                                colors = ButtonDefaults.buttonColors(containerColor = QrGlassTheme.surfaceRaised, contentColor = QrGlassTheme.text),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Share") }
                        }
                        TextButton(
                            onClick = {
                                if (selectedType == QrType.WIFI) {
                                    showWifiSaveConfirmation = true
                                } else {
                                    saveGeneratedQrToGallery(
                                        context, galleryRepository, qrBitmap, generatedPayload, selectedType,
                                        text, wifiName, wifiSecurity, contactName, contactPhone, contactEmail,
                                        selectedPaletteIndex, selectedModuleStyle, exportSize, includeLogo, customLogoFile,
                                        confirmSensitiveWifi = false,
                                        scope = coroutineScope,
                                        isSaving = isSavingToGallery,
                                        onSaving = { isSavingToGallery = it },
                                        onSaved = { coroutineScope.launch { refreshGalleryEntriesSerialized(); message = "Saved to My Gallery." } },
                                        onError = { message = it }
                                    )
                                }
                            },
                            enabled = qrBitmap != null && generatedPayload != null && !isSavingToGallery,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("＋  Save to Gallery", color = QrGlassTheme.accent) }
                    }
                }

                if (scanHistory.isNotEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth().border(1.dp, QrGlassTheme.border, RoundedCornerShape(18.dp)), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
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
                    Text("QRCraft • v0.6", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                            }
                        }
                        }
                    }
                    QrBottomNavigation(
                        selected = selectedDestination,
                        onSelect = { selectedDestination = it }
                    )
                }
            }
        }
    }

    if (showWifiSaveConfirmation) {
        AlertDialog(
            onDismissRequest = { showWifiSaveConfirmation = false },
            title = { Text("Save Wi-Fi QR to Gallery?") },
            text = { Text("This QR code contains your Wi-Fi password. Anyone with access to this device's saved gallery could view or share it. Save it only if you trust this device.") },
            confirmButton = {
                TextButton(onClick = {
                    showWifiSaveConfirmation = false
                    saveGeneratedQrToGallery(
                        context, galleryRepository, qrBitmap, generatedPayload, selectedType,
                        text, wifiName, wifiSecurity, contactName, contactPhone, contactEmail,
                        selectedPaletteIndex, selectedModuleStyle, exportSize, includeLogo, customLogoFile,
                        confirmSensitiveWifi = true,
                        scope = coroutineScope,
                        isSaving = isSavingToGallery,
                        onSaving = { isSavingToGallery = it },
                        onSaved = { coroutineScope.launch { refreshGalleryEntriesSerialized(); message = "Wi-Fi QR saved to this device." } },
                        onError = { message = it }
                    )
                }) { Text("Save on this device") }
            },
            dismissButton = { TextButton(onClick = { showWifiSaveConfirmation = false }) { Text("Cancel") } }
        )
    }
}


private data class RestoredGalleryDesign(
    val type: QrType,
    val text: String,
    val wifiName: String,
    val wifiPassword: String,
    val wifiSecurity: String,
    val contactName: String,
    val contactPhone: String,
    val contactEmail: String,
    val bitmap: Bitmap
)

private fun restoreGalleryEntry(entry: QrGalleryEntry, repository: QrGalleryRepository): RestoredGalleryDesign? {
    val bytes = repository.loadPng(entry) ?: return null
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    return RestoredGalleryDesign(
        type = entry.type,
        text = entry.text,
        wifiName = entry.wifiName,
        wifiPassword = extractWifiPasswordFromPayload(entry.payload),
        wifiSecurity = entry.wifiSecurity,
        contactName = entry.contactName,
        contactPhone = entry.contactPhone,
        contactEmail = entry.contactEmail,
        bitmap = bitmap
    )
}

private fun saveGeneratedQrToGallery(
    context: android.content.Context,
    repository: QrGalleryRepository,
    bitmap: Bitmap?,
    payload: String?,
    type: QrType,
    text: String,
    wifiName: String,
    wifiSecurity: String,
    contactName: String,
    contactPhone: String,
    contactEmail: String,
    paletteIndex: Int,
    moduleStyle: QrModuleStyle,
    exportSize: Int,
    includeLogo: Boolean,
    customLogoFile: File?,
    confirmSensitiveWifi: Boolean,
    scope: CoroutineScope,
    isSaving: Boolean,
    onSaving: (Boolean) -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    if (isSaving) return
    if (bitmap == null || payload.isNullOrBlank()) {
        onError("Generate a QR code before saving.")
        return
    }
    val now = System.currentTimeMillis()
    val entry = QrGalleryEntry(
        id = "",
        title = "${type.label} QR ${java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(now))}",
        type = type,
        payload = payload,
        text = if (type == QrType.URL || type == QrType.TEXT) text else "",
        wifiName = if (type == QrType.WIFI) wifiName else "",
        wifiSecurity = if (type == QrType.WIFI) wifiSecurity else "WPA",
        contactName = if (type == QrType.CONTACT) contactName else "",
        contactPhone = if (type == QrType.CONTACT) contactPhone else "",
        contactEmail = if (type == QrType.CONTACT) contactEmail else "",
        paletteIndex = paletteIndex,
        moduleStyle = moduleStyle,
        exportSize = exportSize,
        includeLogo = includeLogo,
        imageFileName = "",
        createdAt = now,
        updatedAt = now
    )
    // Snapshot the selected logo before launching background work. The editor may
    // replace/delete its temporary file while the gallery save is still running.
    val logoBytes = if (includeLogo && customLogoFile != null) {
        runCatching { customLogoFile.readBytes() }.getOrElse {
            onError(it.message ?: "Could not read the selected logo.")
            return
        }
    } else null
    onSaving(true)
    scope.launch {
        onError("Saving QR to your gallery…")
        try {
            val result = withContext(Dispatchers.IO) {
                runCatching { repository.saveBitmap(entry, bitmap, confirmSensitiveWifi, logoBytes) }
            }
            result.onSuccess { onSaved() }
                .onFailure { onError(it.message ?: "Could not save this QR design.") }
        } finally {
            onSaving(false)
        }
    }
}

private fun createQrBitmap(
    content: String,
    foregroundColor: Int,
    backgroundColor: Int,
    moduleStyle: QrModuleStyle,
    size: Int,
    addLogo: Boolean,
    context: android.content.Context,
    customLogoFile: File?
): Bitmap? {
    if (content.isBlank() || size !in listOf(640, 1024, 1600)) return null
    return runCatching {
        val margin = 4
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to margin,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        // Ask ZXing for the native module grid, not a pre-scaled pixel bitmap.
        // Scaling a size x size BitMatrix made every "module" one pixel wide,
        // which is why Rounded and Dots previously looked identical to Square.
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 1, 1, hints)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foregroundColor
            style = Paint.Style.FILL
        }
        val module = size.toFloat() / matrix.width
        for (x in 0 until matrix.width) {
            for (y in 0 until matrix.height) {
                if (!matrix[x, y]) continue
                val left = x * module
                val top = y * module
                val right = left + module
                val bottom = top + module
                val inFinderZone = isFinderPatternModule(
                    x - margin,
                    y - margin,
                    matrix.width - margin * 2
                )
                when {
                    inFinderZone || moduleStyle == QrModuleStyle.SQUARE ->
                        canvas.drawRect(left, top, right, bottom, paint)
                    moduleStyle == QrModuleStyle.ROUNDED -> {
                        // Leave a small, even channel between modules so the rounded
                        // silhouette remains visible at both high and low QR densities.
                        val inset = qrModuleInset(module)
                        val radius = qrModuleCornerRadius(module)
                        canvas.drawRoundRect(
                            RectF(left + inset, top + inset, right - inset, bottom - inset),
                            radius,
                            radius,
                            paint
                        )
                    }
                    moduleStyle == QrModuleStyle.DOTS ->
                        canvas.drawCircle(left + module / 2f, top + module / 2f, qrModuleDotRadius(module), paint)
                }
            }
        }
        if (addLogo) {
            val logo = customLogoFile?.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
                ?: BitmapFactory.decodeResource(context.resources, R.drawable.qrcraft_qr_logo)
                ?: error("QRCraft logo asset could not be loaded.")
            val boxSize = size * 0.19f
            val center = size / 2f
            val box = RectF(center - boxSize / 2f, center - boxSize / 2f, center + boxSize / 2f, center + boxSize / 2f)
            val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(box, boxSize * 0.16f, boxSize * 0.16f, platePaint)
            val inset = boxSize * 0.10f
            val available = RectF(box.left + inset, box.top + inset, box.right - inset, box.bottom - inset)
            val scale = minOf(available.width() / logo.width, available.height() / logo.height)
            val logoWidth = logo.width * scale
            val logoHeight = logo.height * scale
            val destination = RectF(
                available.centerX() - logoWidth / 2f,
                available.centerY() - logoHeight / 2f,
                available.centerX() + logoWidth / 2f,
                available.centerY() + logoHeight / 2f
            )
            canvas.drawBitmap(logo, null, destination, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            logo.recycle()
        }
        bitmap
    }.getOrNull()
}

private data class RestoredActionQrFields(
    val emailAddress: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val phoneNumber: String = "",
    val smsNumber: String = "",
    val smsMessage: String = ""
)

private fun restoreActionQrFields(type: QrType, payload: String): RestoredActionQrFields {
    return when (type) {
        QrType.EMAIL -> {
            val uri = runCatching { java.net.URI(payload) }.getOrNull()
            val address = uri?.rawSchemeSpecificPart?.substringBefore("?").orEmpty()
            val query = uri?.rawQuery.orEmpty().split("&").mapNotNull { part ->
                val key = part.substringBefore("=", "")
                val value = part.substringAfter("=", "")
                if (key.isBlank()) null else key to java.net.URLDecoder.decode(value, Charsets.UTF_8.name())
            }.toMap()
            RestoredActionQrFields(
                emailAddress = java.net.URLDecoder.decode(address, Charsets.UTF_8.name()),
                emailSubject = query["subject"].orEmpty(),
                emailBody = query["body"].orEmpty()
            )
        }
        QrType.PHONE -> RestoredActionQrFields(phoneNumber = payload.removePrefix("tel:"))
        QrType.SMS -> {
            val content = payload.removePrefix("SMSTO:")
            RestoredActionQrFields(smsNumber = content.substringBefore(":"), smsMessage = content.substringAfter(":", ""))
        }
        else -> RestoredActionQrFields()
    }
}
