package com.txttitle.sakuku

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.local.KATEGORI_PEMASUKAN
import com.txttitle.sakuku.data.local.KATEGORI_PENGELUARAN
import com.txttitle.sakuku.data.local.TxSource
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.navigation.SakuKuViewModel
import com.txttitle.sakuku.ui.screens.LabeledDropdownField
import com.txttitle.sakuku.ui.screens.LabeledFormField
import com.txttitle.sakuku.ui.screens.TransactionTypeSegmentedToggle
import com.txttitle.sakuku.ui.screens.VoiceInputSheet
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.ModalSheetShape
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.SakuKuRadius
import com.txttitle.sakuku.ui.theme.SakuKuTheme

class QuickAddActivity : ComponentActivity() {
    private val viewModel: SakuKuViewModel by viewModels()
    private var activeMode by mutableStateOf(MODE_MANUAL)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activeMode = intent.getStringExtra(EXTRA_MODE) ?: MODE_MANUAL

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var isSaving by remember { mutableStateOf(false) }
            SakuKuTheme(darkTheme = state.prefs.darkMode) {
                if (activeMode == MODE_VOICE) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        VoiceInputSheet(
                            parseVoiceSmart = viewModel::parseVoiceSmart,
                            onSaveAll = { items ->
                                if (isSaving || items.isEmpty()) return@VoiceInputSheet
                                isSaving = true
                                viewModel.saveTransactionsBatch(
                                    items = items,
                                    source = TxSource.WIDGET,
                                    onDone = {
                                        Toast.makeText(
                                            this@QuickAddActivity,
                                            "${items.size} transaksi disimpan dari Widget.",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        finish()
                                    },
                                )
                            },
                            onDismiss = { finish() },
                        )
                    }
                } else {
                    QuickManualOverlay(
                        defaultKantong = state.prefs.defaultKantong,
                        isSaving = isSaving,
                        onSave = { judul, nominal, tipe, kategori, kantong ->
                            if (isSaving) return@QuickManualOverlay
                            isSaving = true
                            viewModel.saveTransaction(
                                judul = judul,
                                nominal = nominal,
                                tipe = tipe,
                                kategori = kategori,
                                kantong = kantong,
                                catatan = "Dicatat cepat dari Widget",
                                isPrioritas = false,
                                source = TxSource.WIDGET,
                                onDone = {
                                    Toast.makeText(
                                        this@QuickAddActivity,
                                        "Transaksi dicatat.",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    finish()
                                },
                            )
                        },
                        onDismiss = { finish() },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        activeMode = intent.getStringExtra(EXTRA_MODE) ?: MODE_MANUAL
    }

    companion object {
        const val EXTRA_MODE = "quick_add_mode"
        const val MODE_MANUAL = "manual"
        const val MODE_VOICE = "voice"
    }
}

@Composable
private fun QuickManualOverlay(
    defaultKantong: String,
    isSaving: Boolean,
    onSave: (String, Long, String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    var tipe by remember { mutableStateOf("PENGELUARAN") }
    var judul by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }
    var kategori by remember { mutableStateOf(KATEGORI_PENGELUARAN.first()) }
    var kantong by remember { mutableStateOf(defaultKantong.ifBlank { KANTONG_LIST.first() }) }
    var kantongTouched by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(defaultKantong) {
        if (!kantongTouched && defaultKantong in KANTONG_LIST) {
            kantong = defaultKantong
        }
    }

    val kategoriOptions = if (tipe == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = ModalSheetShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Catat Cepat",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = ext.textMuted)
                    }
                }

                TransactionTypeSegmentedToggle(
                    selectedType = tipe,
                    onSelect = { newType ->
                        tipe = newType
                        val allowed = if (newType == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN
                        if (kategori !in allowed) kategori = allowed.first()
                    },
                )

                LabeledFormField(
                    label = "Judul",
                    value = judul,
                    placeholder = "Contoh: Parkir, Kopi, Transfer",
                    onValueChange = {
                        judul = it.take(120)
                        errorMsg = null
                    },
                )

                LabeledFormField(
                    label = "Nominal (Rp)",
                    value = nominalText,
                    placeholder = "0",
                    prefix = "Rp ",
                    keyboardType = KeyboardType.Number,
                    onValueChange = {
                        nominalText = FormatUtils.formatInputDigits(it)
                        errorMsg = null
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        LabeledDropdownField(
                            label = "Kategori",
                            selected = if (kategori in kategoriOptions) kategori else kategoriOptions.first(),
                            options = kategoriOptions,
                            onSelect = { kategori = it },
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        LabeledDropdownField(
                            label = "Kantong",
                            selected = if (kantong in KANTONG_LIST) kantong else KANTONG_LIST.first(),
                            options = KANTONG_LIST,
                            onSelect = {
                                kantong = it
                                kantongTouched = true
                            },
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = ext.expense)
                }

                Button(
                    onClick = {
                        val cleanJudul = judul.trim()
                        val nominalVal = FormatUtils.parseInputDigits(nominalText)
                        when {
                            cleanJudul.isEmpty() -> errorMsg = "Judul wajib diisi."
                            nominalVal <= 0L -> errorMsg = "Nominal wajib lebih dari Rp 0."
                            else -> onSave(cleanJudul, nominalVal, tipe, kategori, kantong)
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(SakuKuRadius.Lg),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ext.isDark) LimeAccent else PinePrimary,
                        contentColor = if (ext.isDark) PineDeep else Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
