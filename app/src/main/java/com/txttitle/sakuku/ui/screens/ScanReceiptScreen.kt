package com.txttitle.sakuku.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.net.Uri
import android.view.Surface as AndroidSurface
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text as MlKitText
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.abs
import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.local.KATEGORI_PEMASUKAN
import com.txttitle.sakuku.data.local.KATEGORI_PENGELUARAN
import com.txttitle.sakuku.data.remote.ParsedReceiptItemDto
import com.txttitle.sakuku.data.repository.ReceiptParseOutcome
import com.txttitle.sakuku.data.repository.SakuKuRepository
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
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
    var isNonReceipt by remember { mutableStateOf(false) }

    var judul by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }
    var tipe by remember { mutableStateOf("PENGELUARAN") }
    var kategori by remember { mutableStateOf(KATEGORI_PENGELUARAN.first()) }
    var kantong by remember { mutableStateOf(defaultKantong.ifBlank { KANTONG_LIST.first() }) }
    var catatan by remember { mutableStateOf("") }
    var isPrioritas by remember { mutableStateOf(false) }
    var parsedItems by remember { mutableStateOf<List<ParsedReceiptItemDto>>(emptyList()) }
    var formError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var previewUseCaseRef by remember { mutableStateOf<Preview?>(null) }
    var isScreenActive by remember { mutableStateOf(true) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setTargetRotation(AndroidSurface.ROTATION_0)
            .build()
    }
    var showItemsExpanded by remember { mutableStateOf(false) }

    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(Unit) {
        onDispose {
            isScreenActive = false
            runCatching {
                val p = previewUseCaseRef
                if (p != null) {
                    cameraProviderRef?.unbind(p, imageCapture)
                } else {
                    cameraProviderRef?.unbind(imageCapture)
                }
            }
            recognizer.close()
        }
    }

    fun clearPreviewAndReset() {
        val old = previewFile
        previewFile = null
        if (old != null && old.exists()) {
            runCatching { old.delete() }
        }
        parseMode = null
        parseWarning = null
        isNonReceipt = false
        parsedItems = emptyList()
        formError = null
        processError = null
        isSaving = false
    }

    fun processImageUri(uri: Uri, deleteTempFile: File? = null) {
        if (isProcessing) {
            deleteTempFile?.let { runCatching { it.delete() } }
            return
        }
        scope.launch {
            isProcessing = true
            processError = null
            formError = null
            parseWarning = null
            isNonReceipt = false
            showItemsExpanded = false
            val oldPreview = previewFile
            try {
                val compressed = compressReceipt(uri)
                if (oldPreview != null && oldPreview != compressed && oldPreview.exists()) {
                    runCatching { oldPreview.delete() }
                }
                previewFile = compressed
                // Crop white thermal paper off the main thread so scanning animation stays smooth.
                // Do not call Bitmap.recycle() manually because ML Kit may still read native memory on cancellation.
                val ocrText = withContext(Dispatchers.Default) {
                    try {
                        val decoded = BitmapFactory.decodeFile(compressed.absolutePath)
                        if (decoded != null) {
                            val prepared = prepareReceiptBitmapForOcr(decoded)
                            val input = InputImage.fromBitmap(prepared, 0)
                            val result = recognizer.process(input).await()
                            extractLinesOrderedByRow(result)
                        } else {
                            val input = InputImage.fromFilePath(context, Uri.fromFile(compressed))
                            val result = recognizer.process(input).await()
                            extractLinesOrderedByRow(result)
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: OutOfMemoryError) {
                        ""
                    } catch (_: Exception) {
                        ""
                    }
                }
                // Keep scanning beam visible briefly so capture feedback reads clearly
                val outcome = parseReceiptSmart(compressed, ocrText)
                delay(450)
                parseMode = outcome.mode
                parseWarning = outcome.warning
                isNonReceipt = !outcome.isLikelyReceipt
                val r = outcome.receipt
                judul = if (outcome.isLikelyReceipt) r.judul else ""
                nominalText = if (r.nominal > 0L) FormatUtils.cleanInputDigits(r.nominal.toString()) else ""
                tipe = if (r.tipe == "PEMASUKAN") "PEMASUKAN" else "PENGELUARAN"
                val allowedKat = if (tipe == "PEMASUKAN") KATEGORI_PEMASUKAN else KATEGORI_PENGELUARAN
                kategori = if (r.kategori in allowedKat) r.kategori else allowedKat.last()
                kantong = if (r.kantong in KANTONG_LIST) r.kantong else defaultKantong
                catatan = r.catatan
                isPrioritas = r.isPrioritas && tipe == "PENGELUARAN"
                parsedItems = r.items
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: OutOfMemoryError) {
                processError = "Ukuran foto terlalu besar untuk diproses."
            } catch (e: Exception) {
                processError = e.message ?: "Gagal memproses foto struk."
            } finally {
                deleteTempFile?.let { runCatching { if (it.exists()) it.delete() } }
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
            .navigationBarsPadding()
            .imePadding(),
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
                    onClick = { clearPreviewAndReset() },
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
                                        if (!isScreenActive || previewFile != null) return@addListener
                                        runCatching {
                                            val provider = cameraProviderFuture.get()
                                            previewView.display?.rotation?.let { rot ->
                                                imageCapture.targetRotation = rot
                                            }
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            cameraProviderRef = provider
                                            previewUseCaseRef = preview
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
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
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

                    val shutterInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            if (isProcessing) return@Surface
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
                                        processImageUri(Uri.fromFile(tempFile), deleteTempFile = tempFile)
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        runCatching { if (tempFile.exists()) tempFile.delete() }
                                        processError = exception.message ?: "Gagal mengambil foto."
                                    }
                                },
                            )
                        },
                        interactionSource = shutterInteraction,
                        modifier = Modifier
                            .size(68.dp)
                            .pressScale(shutterInteraction, pressedScale = 0.90f),
                        shape = CircleShape,
                        color = LimeAccent,
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.72f)),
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
            // Review & Save state: upright preview with scanning laser + compact Catat-style form + sticky bottom CTA
            val kategoriOptions = if (tipe == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(if (isProcessing) 3f / 4f else 16f / 9f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0A0D0B)),
                        ) {
                            AsyncImage(
                                model = previewFile,
                                contentDescription = "Pratinjau struk",
                                contentScale = if (isProcessing) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (isProcessing) {
                                val scanTransition = rememberInfiniteTransition(label = "receiptScanLaser")
                                val beamFrac by scanTransition.animateFloat(
                                    initialValue = 0.06f,
                                    targetValue = 0.94f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 1250, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse,
                                    ),
                                    label = "scanBeamY",
                                )
                                val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.24f)),
                                )
                                // Sweeping emerald glow band + bright lime laser line
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .graphicsLayer {
                                            translationY = (beamFrac * heightPx) - 32.dp.toPx()
                                        }
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    LimeAccent.copy(alpha = 0.22f),
                                                    LimeAccent.copy(alpha = 0.04f),
                                                ),
                                            ),
                                        ),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .graphicsLayer {
                                            translationY = beamFrac * heightPx
                                        }
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, LimeAccent, LimeAccent, Color.Transparent),
                                            ),
                                        ),
                                )
                                Surface(
                                    shape = RoundedCornerShape(9999.dp),
                                    color = Color(0xD90A261E),
                                    border = BorderStroke(0.8.dp, LimeAccent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 14.dp),
                                ) {
                                    Text(
                                        text = "Memindai struk...",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = LimeAccent,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (!isProcessing && isNonReceipt) {
                        item {
                            SakuKuCard(cornerRadius = 20.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(ext.amberBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            tint = ext.amber,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Text(
                                        text = "Bukan foto struk",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Tidak ditemukan nominal atau rincian belanja pada foto ini. Pastikan kertas struk terlihat utuh, tidak miring, dan cukup cahaya.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textMuted,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { isNonReceipt = false },
                                            shape = RoundedCornerShape(9999.dp),
                                            border = BorderStroke(1.dp, ext.borderControl),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp),
                                        ) {
                                            Text("Isi Manual", color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        Button(
                                            onClick = { clearPreviewAndReset() },
                                            shape = RoundedCornerShape(9999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ext.accent,
                                                contentColor = ext.onAccent,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp),
                                        ) {
                                            Text("Scan Ulang")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isProcessing && !isNonReceipt) {
                        item {
                            SakuKuCard(cornerRadius = 20.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    TransactionTypeSegmentedToggle(
                                        selectedType = tipe,
                                        onSelect = { newType ->
                                            tipe = newType
                                            val allowed = if (newType == "PEMASUKAN") KATEGORI_PEMASUKAN else KATEGORI_PENGELUARAN
                                            if (kategori !in allowed) kategori = allowed.first()
                                        },
                                        height = 42.dp,
                                    )
                                    LabeledFormField(
                                        label = "Merchant / Judul",
                                        value = judul,
                                        placeholder = "Nama toko atau judul",
                                        compact = true,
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
                                        compact = true,
                                        isCurrency = true,
                                        keyboardType = KeyboardType.Number,
                                        onValueChange = {
                                            nominalText = FormatUtils.cleanInputDigits(it)
                                            formError = null
                                        },
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        LabeledDropdownField(
                                            label = "Kategori",
                                            selected = if (kategori in kategoriOptions) kategori else kategoriOptions.first(),
                                            options = kategoriOptions,
                                            compact = true,
                                            onSelect = { kategori = it },
                                            modifier = Modifier.weight(1f),
                                        )
                                        LabeledDropdownField(
                                            label = "Kantong",
                                            selected = if (kantong in KANTONG_LIST) kantong else KANTONG_LIST.first(),
                                            options = KANTONG_LIST,
                                            compact = true,
                                            onSelect = { kantong = it },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    LabeledFormField(
                                        label = "Catatan (Opsional)",
                                        value = catatan,
                                        placeholder = "Keterangan singkat",
                                        compact = true,
                                        singleLine = true,
                                        onValueChange = { catatan = it.take(240) },
                                    )
                                    AnimatedVisibility(visible = !parseWarning.isNullOrBlank() || !processError.isNullOrBlank()) {
                                        Text(
                                            text = processError ?: parseWarning.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (processError != null) ext.expense else ext.amber,
                                        )
                                    }
                                    AnimatedVisibility(visible = formError != null) {
                                        Text(
                                            text = formError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.expense,
                                        )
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
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showItemsExpanded = !showItemsExpanded }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "Item Terdeteksi (${parsedItems.size})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Icon(
                                                imageVector = if (showItemsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (showItemsExpanded) "Tutup daftar item" else "Lihat daftar item",
                                                tint = ext.textMuted,
                                            )
                                        }
                                        AnimatedVisibility(visible = showItemsExpanded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                HorizontalDivider(color = ext.border)
                                                parsedItems.forEach { item ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        val qtyText = if (item.qty % 1.0 == 0.0) {
                                                            item.qty.toInt().toString()
                                                        } else {
                                                            String.format(java.util.Locale.forLanguageTag("id-ID"), "%.2f", item.qty).trimEnd('0').trimEnd(',')
                                                        }
                                                        Text(
                                                            text = "${item.nama} (${qtyText}x)",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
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
                            }
                        }
                    }
                }

                if (!isProcessing && !isNonReceipt) {
                    val saveReceiptInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Button(
                            onClick = {
                                if (isSaving) return@Button
                                val nominalVal = FormatUtils.parseInputDigits(nominalText)
                                val cleanJudul = judul.trim()
                                when {
                                    cleanJudul.isEmpty() -> formError = "Judul tidak boleh kosong."
                                    nominalVal <= 0L -> formError = "Total nominal wajib lebih dari Rp 0."
                                    else -> {
                                        isSaving = true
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
                            enabled = !isSaving,
                            interactionSource = saveReceiptInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .pressScale(saveReceiptInteraction),
                            shape = RoundedCornerShape(9999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.accent,
                                contentColor = ext.onAccent,
                            ),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simpan ke Riwayat", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rebuilds ML Kit OCR lines filtered spatially to the receipt paper column
 * (rejecting deskmat/background words far left/right of price/receipt anchors)
 * and sorted row-by-row with median height + vertical overlap tolerance.
 */
private fun extractLinesOrderedByRow(visionText: MlKitText): String {
    data class BoxedLine(
        val text: String,
        val left: Float,
        val right: Float,
        val top: Float,
        val bottom: Float,
        val centerX: Float,
        val centerY: Float,
        val height: Float,
    )
    val rawLines = mutableListOf<BoxedLine>()
    for (block in visionText.textBlocks) {
        for (line in block.lines) {
            val b = line.boundingBox ?: continue
            val t = line.text.trim()
            if (t.isNotEmpty()) {
                rawLines.add(
                    BoxedLine(
                        text = t,
                        left = b.left.toFloat(),
                        right = b.right.toFloat(),
                        top = b.top.toFloat(),
                        bottom = b.bottom.toFloat(),
                        centerX = b.exactCenterX(),
                        centerY = b.exactCenterY(),
                        height = b.height().coerceAtLeast(10).toFloat(),
                    ),
                )
            }
        }
    }
    if (rawLines.isEmpty()) return visionText.text

    // Identify receipt-anchor lines (prices, totals, metadata) to isolate the paper X column
    val anchorRegex = Regex(
        """(\d{1,3}[.,]\s?\d{3}|\b(?:rp|idr)\s*\d|\b(?:total|subtotal|bayar|tunai|kembalian|diskon|kasir|pesanan|order|waktu|pembayaran|ppn|qty|kode|pelanggan|alamat|jl\.|struk|nota)\b)""",
        RegexOption.IGNORE_CASE,
    )
    val anchors = rawLines.filter { anchorRegex.containsMatchIn(it.text) }
    val allLines = if (anchors.size >= 2) {
        val lefts = anchors.map { it.left }.sorted()
        val rights = anchors.map { it.right }.sorted()
        val p10 = ((lefts.size - 1) * 0.10).toInt()
        val p90 = ((rights.size - 1) * 0.90).toInt()
        val paperLeft = lefts[p10]
        val paperRight = rights[p90]
        val pad = (paperRight - paperLeft).coerceAtLeast(80f) * 0.08f
        val filtered = rawLines.filter { line ->
            // Keep lines whose horizontal center lies tightly inside the receipt column (or that overlap >55%)
            val overlap = minOf(paperRight + pad, line.right) - maxOf(paperLeft - pad, line.left)
            val width = (line.right - line.left).coerceAtLeast(1f)
            line.centerX in (paperLeft - pad)..(paperRight + pad) || overlap >= width * 0.55f
        }
        filtered.ifEmpty { rawLines }
    } else {
        rawLines
    }

    val sortedHeights = allLines.map { it.height }.sorted()
    val medianH = sortedHeights[sortedHeights.size / 2]

    val sorted = allLines.sortedBy { it.centerY }
    val rows = mutableListOf<MutableList<BoxedLine>>()
    for (item in sorted) {
        val lastRow = rows.lastOrNull()
        if (lastRow != null) {
            val refTop = lastRow.map { it.top }.average().toFloat()
            val refBottom = lastRow.map { it.bottom }.average().toFloat()
            val refY = lastRow.map { it.centerY }.average().toFloat()
            val overlap = minOf(refBottom, item.bottom) - maxOf(refTop, item.top)
            val minH = minOf(refBottom - refTop, item.height).coerceAtLeast(1f)
            if (overlap >= minH * 0.35f || abs(item.centerY - refY) <= medianH * 0.65f) {
                lastRow.add(item)
                continue
            }
        }
        rows.add(mutableListOf(item))
    }
    return rows.joinToString("\n") { row ->
        row.sortedBy { it.left }.joinToString(" ") { it.text }
    }
}

/**
 * Detects a bright neutral-white thermal receipt sitting on a darker surface (e.g. deskmat),
 * crops ML Kit's input to the paper region so surrounding text ("AUSTRALIA", "NORTH PACIFIC OCEAN")
 * is physically excluded, and applies gentle contrast boost for faint thermal ink.
 * Full-white digital screenshots remain completely untouched.
 */
private fun prepareReceiptBitmapForOcr(source: Bitmap): Bitmap {
    val w = source.width
    val h = source.height
    if (w < 200 || h < 200) return source

    fun isBrightPaperPixel(px: Int): Boolean {
        val r = AndroidColor.red(px)
        val g = AndroidColor.green(px)
        val b = AndroidColor.blue(px)
        val maxC = maxOf(r, maxOf(g, b))
        val minC = minOf(r, minOf(g, b))
        val lum = (r * 299 + g * 587 + b * 114) / 1000
        return lum >= 145 && (maxC - minC) <= 52
    }

    // Check if left/right outer edges are mostly dark (confirms physical receipt photo, not white screenshot)
    val edgeSamples = 20
    var darkEdgeHits = 0
    for (i in 1..edgeSamples) {
        val y = (h * i) / (edgeSamples + 1)
        val leftDark = !isBrightPaperPixel(source[(w * 0.03f).toInt().coerceIn(0, w - 1), y])
        val rightDark = !isBrightPaperPixel(source[(w * 0.97f).toInt().coerceIn(0, w - 1), y])
        if (leftDark && rightDark) darkEdgeHits++
    }
    if (darkEdgeHits < (edgeSamples * 0.55f).toInt()) {
        // White background digital screenshot or full-frame receipt: leave intact
        return source
    }

    // Locate the longest neutral-white horizontal span across middle rows
    val stepX = (w / 140).coerceAtLeast(1)
    val leftEdges = mutableListOf<Int>()
    val rightEdges = mutableListOf<Int>()
    val yMin = (h * 0.14f).toInt()
    val yMax = (h * 0.86f).toInt()
    val rowCount = 18
    for (rIdx in 0 until rowCount) {
        val y = yMin + ((yMax - yMin) * rIdx) / (rowCount - 1).coerceAtLeast(1)
        var bestStart = -1
        var bestLen = 0
        var curStart = -1
        var curLen = 0
        var gap = 0
        var x = 0
        while (x < w) {
            if (isBrightPaperPixel(source[x, y])) {
                if (curStart < 0) curStart = x
                curLen += stepX
                gap = 0
            } else if (curStart >= 0) {
                gap += stepX
                if (gap <= w * 0.03f) {
                    curLen += stepX
                } else {
                    if (curLen > bestLen) {
                        bestStart = curStart
                        bestLen = curLen - gap
                    }
                    curStart = -1
                    curLen = 0
                    gap = 0
                }
            }
            x += stepX
        }
        if (curStart >= 0 && curLen > bestLen) {
            bestStart = curStart
            bestLen = curLen
        }
        val frac = bestLen.toFloat() / w.toFloat()
        if (bestStart >= 0 && frac in 0.22f..0.90f) {
            leftEdges.add(bestStart)
            rightEdges.add((bestStart + bestLen).coerceAtMost(w))
        }
    }
    if (leftEdges.size < 6) return source

    leftEdges.sort()
    rightEdges.sort()
    val p20 = ((leftEdges.size - 1) * 0.20).toInt()
    val p80 = ((rightEdges.size - 1) * 0.80).toInt()
    val cropLeft = (leftEdges[p20] + (w * 0.008f).toInt()).coerceIn(0, w - 100)
    val cropRight = (rightEdges[p80] - (w * 0.008f).toInt()).coerceIn(cropLeft + 100, w)
    if ((cropRight - cropLeft) < w * 0.22f) return source

    // Find vertical bounds inside the detected horizontal strip
    var cropTop = 0
    var cropBottom = h
    val midX1 = cropLeft + (cropRight - cropLeft) / 4
    val midX2 = cropLeft + (cropRight - cropLeft) / 2
    val midX3 = cropLeft + ((cropRight - cropLeft) * 3) / 4
    val stepY = (h / 140).coerceAtLeast(1)
    var y = 0
    while (y < h / 2) {
        val brightHits = listOf(midX1, midX2, midX3).count { isBrightPaperPixel(source[it, y]) }
        if (brightHits >= 2) {
            cropTop = (y - stepY * 3).coerceAtLeast(0)
            break
        }
        y += stepY
    }
    y = h - 1
    while (y > h / 2) {
        val brightHits = listOf(midX1, midX2, midX3).count { isBrightPaperPixel(source[it, y]) }
        if (brightHits >= 2) {
            cropBottom = (y + stepY * 3).coerceAtMost(h)
            break
        }
        y -= stepY
    }
    val cropW = (cropRight - cropLeft).coerceAtLeast(1)
    val cropH = (cropBottom - cropTop).coerceAtLeast(1)
    if (cropH < h * 0.22f) return source

    val cropped = Bitmap.createBitmap(source, cropLeft, cropTop, cropW, cropH)
    // Gentle contrast boost helps faint thermal header text read sharply
    val out = createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    val contrast = 1.22f
    val translate = (-0.5f * contrast + 0.5f) * 255f
    val cm = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    val paint = AndroidPaint().apply { colorFilter = ColorMatrixColorFilter(cm) }
    canvas.drawBitmap(cropped, 0f, 0f, paint)
    if (cropped !== source && cropped !== out) cropped.recycle()
    return out
}
