package com.txttitle.sakuku.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.txttitle.sakuku.data.remote.ParsedVoiceTxDto
import com.txttitle.sakuku.data.repository.VoiceParseOutcome
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.ModernTextField
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.ModalSheetShape
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.SakuKuRadius
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceInputSheet(
    parseVoiceSmart: suspend (String) -> VoiceParseOutcome,
    onSaveAll: (List<ParsedVoiceTxDto>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalSakuKuColors.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var isListening by remember { mutableStateOf(false) }
    var isParsing by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }
    var statusWarning by remember { mutableStateOf<String?>(null) }
    var parseMode by remember { mutableStateOf<String?>(null) }
    val parsedItems = remember { mutableStateListOf<ParsedVoiceTxDto>() }
    var parseJob by remember { mutableStateOf<Job?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val speechAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    val recognizer = remember {
        if (speechAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    fun analyzeTranscript(text: String) {
        if (text.trim().isEmpty()) {
            statusError = "Ucapkan atau ketik kalimat transaksi dulu."
            statusWarning = null
            return
        }
        parseJob?.cancel()
        parseJob = scope.launch {
            isParsing = true
            statusError = null
            statusWarning = null
            val outcome = parseVoiceSmart(text.trim())
            parseMode = outcome.mode
            parsedItems.clear()
            parsedItems.addAll(outcome.transactions)
            if (parsedItems.isEmpty()) {
                statusError = outcome.warning
                    ?: "Kalimat belum memuat nominal transaksi. Contoh: \"pengeluaran 50 ribu gopay\"."
            } else if (!outcome.warning.isNullOrBlank()) {
                statusWarning = outcome.warning
            }
            isParsing = false
        }
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusError = null
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    statusError = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Suara belum terdengar jelas. Coba ulangi atau ketik di bawah."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon belum diberikan."
                        else -> "Mikrofon gagal membaca suara. Anda tetap bisa mengetik kalimat di bawah."
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        transcript = spoken
                        analyzeTranscript(spoken)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) transcript = partial
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            },
        )
        onDispose {
            runCatching { recognizer?.destroy() }
        }
    }

    fun startListening() {
        if (recognizer == null) {
            statusError = "Layanan pengenalan suara tidak tersedia di perangkat ini. Ketik kalimat transaksi di bawah."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Contoh: pengeluaran 50 ribu gopay")
        }
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            statusError = "Tidak bisa menyalakan mikrofon. Gunakan kolom teks di bawah."
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (granted) startListening()
    }

    ModalBottomSheet(
        onDismissRequest = {
            runCatching { recognizer?.stopListening() }
            onDismiss()
        },
        sheetState = sheetState,
        shape = ModalSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Catat dengan Suara",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Coba: \"pengeluaran 50 ribu gopay\" atau \"makan gocap tunai\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = ext.textMuted)
                }
            }

            // Mic button with pulse animation strictly ONLY while listening
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val pulseScale = if (isListening) {
                    val transition = rememberInfiniteTransition(label = "micPulse")
                    val s by transition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.18f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "pulse",
                    )
                    s
                } else {
                    1f
                }

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            if (isListening) ext.expenseBg else MaterialTheme.colorScheme.primaryContainer,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = {
                            if (isListening) {
                                runCatching { recognizer?.stopListening() }
                                isListening = false
                            } else if (hasAudioPermission) {
                                startListening()
                            } else {
                                permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        color = if (isListening) Color(0xFFBE123C) else LimeAccent,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isListening) "Berhenti merekam" else "Mulai bicara",
                                tint = if (isListening) Color.White else PineDeep,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }

            Text(
                text = when {
                    isListening -> "Mendengarkan (Bahasa Indonesia)..."
                    isParsing -> "Menganalisis kalimat transaksi..."
                    else -> "Ketuk mikrofon untuk bicara, atau ketik di bawah"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isListening) ext.expense else ext.textMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            ModernTextField(
                value = transcript,
                onValueChange = {
                    transcript = it.take(240)
                    statusError = null
                    statusWarning = null
                },
                placeholder = "Contoh: beli kopi 25 ribu pakai gopay dan parkir 5 ribu tunai",
                singleLine = false,
                minLines = 2,
                maxLines = 3,
            )

            OutlinedButton(
                onClick = { analyzeTranscript(transcript) },
                enabled = !isParsing && transcript.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ext.borderControl),
            ) {
                if (isParsing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Analisis Kalimat", color = MaterialTheme.colorScheme.onSurface)
            }

            AnimatedVisibility(
                visible = statusError != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.expenseBg,
                    border = BorderStroke(0.6.dp, ext.expense.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = ext.expense,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = statusError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.expense,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = statusWarning != null && statusError == null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.amberBg,
                    border = BorderStroke(0.6.dp, ext.amber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = ext.amber,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = statusWarning.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.amber,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = parsedItems.isNotEmpty(),
                enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pratinjau (${parsedItems.size} transaksi)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    parsedItems.forEachIndexed { idx, item ->
                        val isIncome = item.tipe == "PEMASUKAN"
                        SakuKuCard(cornerRadius = 14.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.judul,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${item.kategori} • ${item.kantong}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textMuted,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = FormatUtils.formatSignedRp(item.nominal, item.tipe),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = if (isIncome) ext.income else ext.expense,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                                IconButton(
                                    onClick = {
                                        if (idx in parsedItems.indices && parsedItems[idx] == item) {
                                            parsedItems.removeAt(idx)
                                        } else {
                                            parsedItems.remove(item)
                                        }
                                    },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus item",
                                        tint = ext.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isSaving || parsedItems.isEmpty()) return@Button
                            isSaving = true
                            onSaveAll(parsedItems.toList())
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(SakuKuRadius.Lg),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.accent,
                            contentColor = ext.onAccent,
                        ),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simpan Semua (${parsedItems.size})", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
