package com.txttitle.sakuku.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.imePadding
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

@Composable
fun CatatScreen(
    defaultKantong: String,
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
        onCommitted: () -> Unit,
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
    var isSaving by remember { mutableStateOf(false) }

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
            .statusBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            val pillShape = RoundedCornerShape(9999.dp)
            val pillBg = MaterialTheme.colorScheme.surface
            val pillBorder = ext.pillBorder
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Catat",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .pressScale(scanInteraction)
                        .clip(pillShape)
                        .background(pillBg)
                        .border(0.8.dp, pillBorder, pillShape)
                        .clickable(interactionSource = scanInteraction, indication = null, onClick = onOpenScan)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = "Scan struk",
                        tint = ext.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .pressScale(voiceInteraction)
                        .clip(pillShape)
                        .background(pillBg)
                        .border(0.8.dp, pillBorder, pillShape)
                        .clickable(interactionSource = voiceInteraction, indication = null, onClick = onOpenVoice)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Input suara",
                        tint = ext.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Suara",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Compact Form Card so Simpan Transaksi stays visible without scrolling on standard phones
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
                            val list = if (newType == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN
                            if (kategori !in list) kategori = list.first()
                            if (newType == "PEMASUKAN") isPrioritas = false
                        },
                        height = 42.dp,
                    )

                    LabeledFormField(
                        label = "Judul Catatan",
                        value = judul,
                        placeholder = if (tipe == "PENGELUARAN") "Contoh: Makan siang warteg" else "Contoh: Gaji bulanan",
                        compact = true,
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
                        compact = true,
                        isCurrency = true,
                        keyboardType = KeyboardType.Number,
                        onValueChange = { raw ->
                            nominalText = FormatUtils.cleanInputDigits(raw)
                            errorMsg = null
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LabeledDropdownField(
                            label = "Kategori",
                            selected = kategori,
                            options = kategoriOptions,
                            compact = true,
                            onSelect = { kategori = it },
                            modifier = Modifier.weight(1f),
                        )

                        LabeledDropdownField(
                            label = "Kantong",
                            selected = kantong,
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

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = tipe == "PENGELUARAN",
                            enter = expandVertically(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Top,
                            ) + fadeIn(animationSpec = tween(durationMillis = 150)),
                            exit = shrinkVertically(
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(animationSpec = tween(durationMillis = 110)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isPrioritas = !isPrioritas }
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = isPrioritas,
                                    onCheckedChange = { isPrioritas = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ext.accent,
                                        checkmarkColor = ext.onAccent,
                                    ),
                                )
                                Text(
                                    text = "Tandai pengeluaran prioritas",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = errorMsg != null,
                            enter = expandVertically(
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Top,
                            ) + fadeIn(tween(120)),
                            exit = shrinkVertically(
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(tween(100)),
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.expense,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                        }

                        Button(
                            onClick = {
                                if (isSaving) return@Button
                                val cleanJudul = judul.trim()
                                val nominalVal = FormatUtils.parseInputDigits(nominalText)
                                when {
                                    cleanJudul.isEmpty() -> errorMsg = "Judul catatan wajib diisi."
                                    nominalVal <= 0L -> errorMsg = "Nominal wajib lebih dari Rp 0."
                                    else -> {
                                        isSaving = true
                                        onSave(
                                            cleanJudul,
                                            nominalVal,
                                            tipe,
                                            kategori,
                                            kantong,
                                            catatan.trim().takeIf { it.isNotEmpty() },
                                            isPrioritas,
                                        ) {
                                            isSaving = false
                                            judul = ""
                                            nominalText = ""
                                            catatan = ""
                                            isPrioritas = false
                                            errorMsg = null
                                        }
                                    }
                                }
                            },
                            enabled = !isSaving,
                            interactionSource = saveInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressScale(saveInteraction),
                            shape = RoundedCornerShape(9999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.accent,
                                contentColor = ext.onAccent,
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
}

@Composable
internal fun TransactionTypeSegmentedToggle(
    selectedType: String,
    onSelect: (String) -> Unit,
    height: Dp = 46.dp,
) {
    val selectedIdx = if (selectedType == "PEMASUKAN") 1 else 0
    SlidingSegmentedControl(
        options = listOf("Pengeluaran", "Pemasukan"),
        selectedIndex = selectedIdx,
        onSelect = { idx -> onSelect(if (idx == 1) "PEMASUKAN" else "PENGELUARAN") },
        activeBgColor = { idx -> if (idx == 1) Color(0xFF15803D) else Color(0xFFD61F45) },
        activeTextColor = { Color.White },
        height = height,
    )
}

@Composable
internal fun LabeledFormField(
    label: String,
    value: String,
    placeholder: String,
    prefix: String? = null,
    singleLine: Boolean = true,
    compact: Boolean = false,
    isCurrency: Boolean = false,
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
        compact = compact,
        isCurrency = isCurrency,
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
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    ModernDropdownField(
        label = label,
        selected = selected,
        options = options,
        onSelect = onSelect,
        modifier = modifier,
        compact = compact,
    )
}
