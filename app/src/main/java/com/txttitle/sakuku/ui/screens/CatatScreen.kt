package com.txttitle.sakuku.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.local.KATEGORI_PEMASUKAN
import com.txttitle.sakuku.data.local.KATEGORI_PENGELUARAN
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.ModernDropdownField
import com.txttitle.sakuku.ui.components.ModernTextField
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.SlidingSegmentedControl
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun CatatScreen(
    defaultKantong: String,
    hazeState: HazeState,
    bottomContentPadding: Dp = 136.dp,
    onOpenScan: () -> Unit,
    onOpenVoice: () -> Unit,
    onSave: (
        judul: String,
        nominal: Long,
        tipe: String,
        kategori: String,
        kantong: String,
        catatan: String?,
        isPrioritas: Boolean,
    ) -> Unit,
) {
    val ext = LocalSakuKuColors.current
    var tipe by remember { mutableStateOf("PENGELUARAN") }
    var judul by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }
    var kategori by remember { mutableStateOf(KATEGORI_PENGELUARAN.first()) }
    var kantong by remember { mutableStateOf(defaultKantong.ifBlank { KANTONG_LIST.first() }) }
    var catatan by remember { mutableStateOf("") }
    var isPrioritas by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(defaultKantong) {
        if (defaultKantong in KANTONG_LIST && judul.isEmpty() && nominalText.isEmpty()) {
            kantong = defaultKantong
        }
    }

    val kategoriOptions = if (tipe == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN
    val saveInteraction = remember { MutableInteractionSource() }
    val scanInteraction = remember { MutableInteractionSource() }
    val voiceInteraction = remember { MutableInteractionSource() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .hazeSource(hazeState)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Catat Transaksi",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Isi manual, scan struk, atau ucapkan transaksi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted,
                )
            }
        }

        // Quick smart capture row (soft 3D depth, zero boxy outline, zero ripple overlay)
        item {
            val tileShape = RoundedCornerShape(16.dp)
            val tileBg = if (ext.isDark) Color(0xFF141F1A) else Color.White
            val tileBorder = if (ext.isDark) {
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent))
            } else {
                Brush.verticalGradient(listOf(Color.White, Color.Black.copy(alpha = 0.04f)))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .pressScale(scanInteraction)
                        .shadow(
                            elevation = 4.dp,
                            shape = tileShape,
                            ambientColor = if (ext.isDark) Color.Black.copy(alpha = 0.45f) else PineDeep.copy(alpha = 0.08f),
                            spotColor = if (ext.isDark) Color.Black.copy(alpha = 0.45f) else PineDeep.copy(alpha = 0.08f),
                        )
                        .clip(tileShape)
                        .background(tileBg)
                        .border(0.6.dp, tileBorder, tileShape)
                        .clickable(interactionSource = scanInteraction, indication = null, onClick = onOpenScan)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = "Scan struk",
                        tint = if (ext.isDark) LimeAccent else PinePrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scan Struk",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .pressScale(voiceInteraction)
                        .shadow(
                            elevation = 4.dp,
                            shape = tileShape,
                            ambientColor = if (ext.isDark) Color.Black.copy(alpha = 0.45f) else PineDeep.copy(alpha = 0.08f),
                            spotColor = if (ext.isDark) Color.Black.copy(alpha = 0.45f) else PineDeep.copy(alpha = 0.08f),
                        )
                        .clip(tileShape)
                        .background(tileBg)
                        .border(0.6.dp, tileBorder, tileShape)
                        .clickable(interactionSource = voiceInteraction, indication = null, onClick = onOpenVoice)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Suara",
                        tint = if (ext.isDark) LimeAccent else PinePrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Suara",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Main Form Card
        item {
            SakuKuCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Jenis Transaksi",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TransactionTypeSegmentedToggle(
                        selectedType = tipe,
                        onSelect = { newType ->
                            tipe = newType
                            val list = if (newType == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN
                            if (kategori !in list) kategori = list.first()
                            if (newType == "PEMASUKAN") isPrioritas = false
                        },
                    )

                    LabeledFormField(
                        label = "Judul Catatan",
                        value = judul,
                        placeholder = if (tipe == "PENGELUARAN") "Contoh: Makan siang warteg" else "Contoh: Gaji bulanan",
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
                        onValueChange = { raw ->
                            nominalText = FormatUtils.formatInputDigits(raw)
                            errorMsg = null
                        },
                    )

                    LabeledDropdownField(
                        label = "Kategori",
                        selected = kategori,
                        options = kategoriOptions,
                        onSelect = { kategori = it },
                    )

                    LabeledDropdownField(
                        label = "Sumber Kantong / Rekening",
                        selected = kantong,
                        options = KANTONG_LIST,
                        onSelect = { kantong = it },
                    )

                    LabeledFormField(
                        label = "Catatan Tambahan (Opsional)",
                        value = catatan,
                        placeholder = "Keterangan singkat",
                        singleLine = false,
                        onValueChange = { catatan = it.take(240) },
                    )

                    AnimatedVisibility(visible = tipe == "PENGELUARAN") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isPrioritas = !isPrioritas }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isPrioritas,
                                onCheckedChange = { isPrioritas = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = if (ext.isDark) LimeAccent else PinePrimary,
                                    checkmarkColor = if (ext.isDark) PineDeep else Color.White,
                                ),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Tandai sebagai pengeluaran prioritas",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Ditampilkan di ringkasan Prioritas vs Biasa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted,
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.expense,
                        )
                    }

                    Button(
                        onClick = {
                            val cleanJudul = judul.trim()
                            val nominalVal = FormatUtils.parseInputDigits(nominalText)
                            when {
                                cleanJudul.isEmpty() -> errorMsg = "Judul catatan wajib diisi."
                                nominalVal <= 0L -> errorMsg = "Nominal wajib lebih dari Rp 0."
                                else -> {
                                    onSave(
                                        cleanJudul,
                                        nominalVal,
                                        tipe,
                                        kategori,
                                        kantong,
                                        catatan.trim().takeIf { it.isNotEmpty() },
                                        isPrioritas,
                                    )
                                    judul = ""
                                    nominalText = ""
                                    catatan = ""
                                    isPrioritas = false
                                    errorMsg = null
                                }
                            }
                        },
                        interactionSource = saveInteraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .pressScale(saveInteraction),
                        shape = RoundedCornerShape(9999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ext.isDark) LimeAccent else PinePrimary,
                            contentColor = if (ext.isDark) PineDeep else Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Simpan Transaksi",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TransactionTypeSegmentedToggle(
    selectedType: String,
    onSelect: (String) -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val selectedIdx = if (selectedType == "PEMASUKAN") 1 else 0
    SlidingSegmentedControl(
        options = listOf("Pengeluaran", "Pemasukan"),
        selectedIndex = selectedIdx,
        onSelect = { idx -> onSelect(if (idx == 1) "PEMASUKAN" else "PENGELUARAN") },
        activeBgColor = { idx -> if (idx == 1) ext.incomeBg else ext.expenseBg },
        activeTextColor = { idx -> if (idx == 1) ext.income else ext.expense },
        height = 46.dp,
    )
}

@Composable
internal fun LabeledFormField(
    label: String,
    value: String,
    placeholder: String,
    prefix: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit,
) {
    ModernTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        prefix = prefix,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 4,
        keyboardType = keyboardType,
    )
}

@Composable
internal fun LabeledDropdownField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
) {
    ModernDropdownField(
        label = label,
        selected = selected,
        options = options,
        onSelect = onSelect,
    )
}
