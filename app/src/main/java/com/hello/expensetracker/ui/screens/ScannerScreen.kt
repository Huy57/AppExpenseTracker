package com.hello.expensetracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hello.expensetracker.scanner.ReceiptParser
import com.hello.expensetracker.scanner.TextRecognitionHelper
import com.hello.expensetracker.ui.components.themedGlassCard
import com.hello.expensetracker.ui.components.themedGlassEffect
import com.hello.expensetracker.viewmodel.ExpenseViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

private enum class ScannerState {
    CAMERA_PREVIEW, PROCESSING, REVIEW
}

@Composable
fun ScannerScreen(
    viewModel: ExpenseViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scannerState by remember { mutableStateOf(ScannerState.CAMERA_PREVIEW) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Review fields
    var parsedAmount by remember { mutableStateOf("") }
    var parsedNote by remember { mutableStateOf("") }
    var parsedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedCategory by remember { mutableStateOf("Others") }
    var capturedImagePath by remember { mutableStateOf<String?>(null) }
    var rawOcrText by remember { mutableStateOf("") }

    // Shared OCR processing
    fun processOcr(uri: Uri, imagePath: String?) {
        capturedImagePath = imagePath
        scannerState = ScannerState.PROCESSING

        scope.launch {
            try {
                val text = TextRecognitionHelper.recognizeText(context, uri)
                rawOcrText = text
                val parsed = ReceiptParser.parse(text)

                parsedAmount = parsed.totalAmount?.let { "%.0f".format(it) } ?: ""
                parsedNote = parsed.merchantName ?: ""
                parsedDate = parsed.date?.let { normalizeDate(it) } ?: LocalDate.now().toString()
                scannerState = ScannerState.REVIEW
            } catch (e: Exception) {
                Toast.makeText(context, "OCR failed: ${e.message}", Toast.LENGTH_LONG).show()
                scannerState = ScannerState.CAMERA_PREVIEW
            }
        }
    }

    // Gallery picker
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            // Copy to internal storage
            val receiptsDir = File(context.filesDir, "receipts")
            if (!receiptsDir.exists()) receiptsDir.mkdirs()
            val destFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                processOcr(Uri.fromFile(destFile), destFile.absolutePath)
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        // Permission denied - still allow gallery pick
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
                Spacer(Modifier.height(16.dp))
                Text("Camera permission required", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(Modifier.height(8.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant Permission")
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { galleryLauncher.launch("image/*") }) {
                    Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick from Gallery")
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onBack) { Text("Go Back") }
            }
        }
        return
    }

    when (scannerState) {
        ScannerState.CAMERA_PREVIEW -> {
            CameraPreviewScreen(
                onImageCaptured = { file ->
                    processOcr(Uri.fromFile(file), file.absolutePath)
                },
                onGalleryPick = { galleryLauncher.launch("image/*") },
                onBack = onBack
            )
        }

        ScannerState.PROCESSING -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text("Processing receipt...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
            }
        }

        ScannerState.REVIEW -> {
            ReviewReceiptScreen(
                amount = parsedAmount,
                onAmountChange = { parsedAmount = it },
                note = parsedNote,
                onNoteChange = { parsedNote = it },
                date = parsedDate,
                onDateChange = { parsedDate = it },
                selectedCategory = selectedCategory,
                onCategoryChange = { selectedCategory = it },
                rawText = rawOcrText,
                onSave = {
                    val amt = parsedAmount.replace(",", "").toDoubleOrNull()
                    if (amt != null && amt > 0) {
                        viewModel.addExpense(
                            amount = amt,
                            category = selectedCategory,
                            note = parsedNote,
                            date = parsedDate,
                            receiptImagePath = capturedImagePath
                        )
                        Toast.makeText(context, "Expense saved!", Toast.LENGTH_SHORT).show()
                        onBack()
                    } else {
                        Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                    }
                },
                onRetake = {
                    scannerState = ScannerState.CAMERA_PREVIEW
                },
                onDiscard = onBack
            )
        }
    }
}

@Composable
private fun CameraPreviewScreen(
    onImageCaptured: (File) -> Unit,
    onGalleryPick: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().build() }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageCapture
                        )
                    } catch (e: Exception) {
                        // Camera initialization failed
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top bar with back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Scan Receipt",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(40.dp))
        }

        // Bottom controls: Gallery + Capture
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp, start = 40.dp, end = 40.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Gallery button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    .clickable { onGalleryPick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PhotoLibrary, "Gallery", tint = Color.White, modifier = Modifier.size(24.dp))
            }

            // Capture button
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.3f))
                    .border(3.dp, Color.White, CircleShape)
                    .clickable {
                        val receiptsDir = File(context.filesDir, "receipts")
                        if (!receiptsDir.exists()) receiptsDir.mkdirs()
                        val photoFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                        imageCapture.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    onImageCaptured(photoFile)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Toast
                                        .makeText(context, "Capture failed", Toast.LENGTH_SHORT)
                                        .show()
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }

            // Spacer to balance layout
            Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
private fun ReviewReceiptScreen(
    amount: String,
    onAmountChange: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    date: String,
    onDateChange: (String) -> Unit,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    rawText: String,
    onSave: () -> Unit,
    onRetake: () -> Unit,
    onDiscard: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Review Receipt", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDiscard) {
                Icon(Icons.Default.Close, "Discard")
            }
        }

        // Amount field
        Box(modifier = Modifier.fillMaxWidth().themedGlassEffect()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Amount", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = onAmountChange,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    placeholder = { Text("0") }
                )
            }
        }

        // Note/Merchant
        Box(modifier = Modifier.fillMaxWidth().themedGlassCard()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Note / Merchant", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = onNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter note") }
                )
            }
        }

        // Date
        Box(modifier = Modifier.fillMaxWidth().themedGlassCard()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Date", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = date,
                    onValueChange = onDateChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("YYYY-MM-DD") }
                )
            }
        }

        // Category selector
        Box(modifier = Modifier.fillMaxWidth().themedGlassCard()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Category", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseViewModel.CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onCategoryChange(cat) },
                            label = { Text(cat, fontSize = 10.sp) }
                        )
                    }
                }
            }
        }

        // OCR raw text (collapsible)
        if (rawText.isNotEmpty()) {
            var expanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth().themedGlassCard()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("OCR Text", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Icon(
                            if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (expanded) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            rawText,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRetake,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Retake")
            }
            Button(
                onClick = onSave,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}

private fun normalizeDate(rawDate: String): String {
    return try {
        // Try DD/MM/YYYY or DD-MM-YYYY
        val parts = rawDate.split("/", "-")
        when {
            parts.size == 3 && parts[0].length == 4 -> rawDate.replace("/", "-") // YYYY/MM/DD
            parts.size == 3 && parts[2].length == 4 -> "${parts[2]}-${parts[1].padStart(2, '0')}-${parts[0].padStart(2, '0')}" // DD/MM/YYYY
            parts.size == 3 && parts[2].length == 2 -> "20${parts[2]}-${parts[1].padStart(2, '0')}-${parts[0].padStart(2, '0')}" // DD/MM/YY
            else -> LocalDate.now().toString()
        }
    } catch (_: Exception) {
        LocalDate.now().toString()
    }
}
