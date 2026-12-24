package com.txttitle.sakuku.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.local.KATEGORI_PEMASUKAN
import com.txttitle.sakuku.data.local.KATEGORI_PENGELUARAN
import com.txttitle.sakuku.data.local.TxSource
import com.txttitle.sakuku.data.remote.ParsedReceiptItemDto
import com.txttitle.sakuku.data.repository.ReceiptParseOutcome
import com.txttitle.sakuku.data.repository.SakuKuRepository
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.StatusBadge
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.SakuKuRadius
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File

@Composable
fun ScanReceiptScreen(
    sharedImageUri: Uri?,
    onClearSharedImage: () -> Unit,
    defaultKantong: String,
    compressReceipt: suspend (Uri) -> File,
    parseReceiptSmart: suspend (File?, String) -> ReceiptParseOutcome,
    onSaveParsed: (
        judul: String,
        nominal: Long,
        tipe: String,
        kategori: String,
        kantong: String,
        catatan: String?,
        isPrioritas: Boolean,
        receiptLocalPath: String?,
        items: List<SakuKuRepository.ParsedReceiptItemDtoToSave>,
    ) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val ext = LocalSakuKuColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var isProcessing by remember { mutableStateOf(false) }
    var processError by remember { mutableStateOf<String?>(null) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var parseMode by remember { mutableStateOf<String?>(null) }
    var parseWarning by remember { mutableStateOf<String?>(null) }

    var judul by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }
    var tipe by remember { mutableStateOf("PENGELUARAN") }
    var kategori by remember { mutableStateOf(KATEGORI_PENGELUARAN.first()) }
    var kantong by remember { mutableStateOf(defaultKantong.ifBlank { KANTONG_LIST.first() }) }
    var catatan by remember { mutableStateOf("") }
    var isPrioritas by remember { mutableStateOf(false) }
    var parsedItems by remember { mutableStateOf<List<ParsedReceiptItemDto>>(emptyList()) }
    var formError by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(Unit) {
        onDispose { recognizer.close() }
    }

    fun processImageUri(uri: Uri) {
        scope.launch {
            isProcessing = true
            processError = null
            formError = null
            try {
                val compressed = compressReceipt(uri)
                previewFile = compressed
                val ocrText = runCatching {
                    val input = InputImage.fromFilePath(context, Uri.fromFile(compressed))
                    recognizer.process(input).await().text
                }.getOrDefault("")
                val outcome = parseReceiptSmart(compressed, ocrText)
                parseMode = outcome.mode
                parseWarning = outcome.warning
                val r = outcome.receipt
                judul = r.judul
                nominalText = if (r.nominal > 0L) FormatUtils.formatDigits(r.nominal) else ""
                tipe = if (r.tipe == "PEMASUKAN") "PEMASUKAN" else "PENGELUARAN"
                val allowedKat = if (tipe == "PEMASUKAN") KATEGORI_PEMASUKAN else KATEGORI_PENGELUARAN
                kategori = if (r.kategori in allowedKat) r.kategori else allowedKat.last()
                kantong = if (r.kantong in KANTONG_LIST) r.kantong else defaultKantong
                catatan = r.catatan
                isPrioritas = r.isPrioritas && tipe == "PENGELUARAN"
                parsedItems = r.items
            } catch (e: Exception) {
                processError = e.message ?: "Gagal memproses foto struk."
            } finally {
                isProcessing = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) processImageUri(uri)
    }

    LaunchedEffect(sharedImageUri) {
        if (sharedImageUri != null) {
            processImageUri(sharedImageUri)
            onClearSharedImage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "Scan Struk Belanja",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (previewFile != null && !isProcessing) {
                IconButton(
                    onClick = {
                        previewFile = null
                        parseMode = null
                        parseWarning = null
                        parsedItems = emptyList()
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Scan ulang",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        if (previewFile == null) {
            // Camera capture state
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasCameraPermission) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener(
                                    {
                                        runCatching {
                                            val provider = cameraProviderFuture.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            provider.unbindAll()
                                            provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                imageCapture,
                                            )
                                        }
                                    },
                                    ContextCompat.getMainExecutor(ctx),
                                )
                                previewView
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "Izin kamera diperlukan untuk memotret struk. Anda juga bisa memilih foto dari galeri.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LimeAccent,
                                    contentColor = PineDeep,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Izinkan Kamera")
                            }
                        }
                    }
                }

                if (processError != null) {
                    Text(
                        text = processError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.expense,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.borderControl),
                        modifier = Modifier.heightIn(min = 52.dp),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pilih Galeri", color = MaterialTheme.colorScheme.onBackground)
                    }

                    Surface(
                        onClick = {
                            if (!hasCameraPermission) {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                                return@Surface
                            }
                            val tempFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
                            val outputOpts = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                            imageCapture.takePicture(
                                outputOpts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        processImageUri(Uri.fromFile(tempFile))
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        processError = exception.message ?: "Gagal mengambil foto."
                                    }
                                },
                            )
                        },
                        modifier = Modifier.size(68.dp),
                        shape = CircleShape,
                        color = LimeAccent,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Ambil foto struk",
                                tint = PineDeep,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
        } else {
            // Review & Auto-Save parsed receipt state
            val kategoriOptions = if (tipe == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 44.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        AsyncImage(
                            model = previewFile,
                            contentDescription = "Pratinjau struk",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isProcessing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = LimeAccent)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Membaca struk...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isProcessing) {
                    item {
                        SakuKuCard(cornerRadius = 18.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Periksa Hasil Pembacaan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                TransactionTypeSegmentedToggle(
                                    selectedType = tipe,
                                    onSelect = { newType ->
                                        tipe = newType
                                        val allowed = if (newType == "PEMASUKAN") KATEGORI_PEMASUKAN else KATEGORI_PENGELUARAN
                                        if (kategori !in allowed) kategori = allowed.first()
                                    },
                                )
                                LabeledFormField(
                                    label = "Merchant / Judul",
                                    value = judul,
                                    placeholder = "Nama toko atau judul",
                                    onValueChange = {
                                        judul = it.take(120)
                                        formError = null
                                    },
                                )
                                LabeledFormField(
                                    label = "Total Nominal (Rp)",
                                    value = nominalText,
                                    placeholder = "0",
                                    prefix = "Rp ",
                                    keyboardType = KeyboardType.Number,
                                    onValueChange = {
                                        nominalText = FormatUtils.formatInputDigits(it)
                                        formError = null
                                    },
                                )
                                LabeledDropdownField(
                                    label = "Kategori",
                                    selected = if (kategori in kategoriOptions) kategori else kategoriOptions.first(),
                                    options = kategoriOptions,
                                    onSelect = { kategori = it },
                                )
                                LabeledDropdownField(
                                    label = "Kantong / Metode Bayar",
                                    selected = if (kantong in KANTONG_LIST) kantong else KANTONG_LIST.first(),
                                    options = KANTONG_LIST,
                                    onSelect = { kantong = it },
                                )
                                LabeledFormField(
                                    label = "Catatan",
                                    value = catatan,
                                    placeholder = "Keterangan tambahan",
                                    singleLine = false,
                                    onValueChange = { catatan = it.take(240) },
                                )
                                if (formError != null) {
                                    Text(formError!!, style = MaterialTheme.typography.bodySmall, color = ext.expense)
                                }
                            }
                        }
                    }

                    if (parsedItems.isNotEmpty()) {
                        item {
                            SakuKuCard(cornerRadius = 16.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Item Terdeteksi (${parsedItems.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    HorizontalDivider(color = ext.border)
                                    parsedItems.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "${item.nama} (${item.qty.toInt()}x)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = FormatUtils.formatRp(item.subtotal),
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                val nominalVal = FormatUtils.parseInputDigits(nominalText)
                                val cleanJudul = judul.trim()
                                when {
                                    cleanJudul.isEmpty() -> formError = "Judul tidak boleh kosong."
                                    nominalVal <= 0L -> formError = "Total nominal wajib lebih dari Rp 0."
                                    else -> {
                                        onSaveParsed(
                                            cleanJudul,
                                            nominalVal,
                                            tipe,
                                            kategori,
                                            kantong,
                                            catatan.trim().takeIf { it.isNotEmpty() },
                                            isPrioritas,
                                            previewFile?.absolutePath,
                                            parsedItems.map {
                                                SakuKuRepository.ParsedReceiptItemDtoToSave(
                                                    nama = it.nama,
                                                    qty = it.qty,
                                                    harga = it.harga,
                                                    subtotal = it.subtotal,
                                                )
                                            },
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(SakuKuRadius.Lg),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ext.isDark) LimeAccent else PinePrimary,
                                contentColor = if (ext.isDark) PineDeep else Color.White,
                            ),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simpan Otomatis ke Riwayat", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
