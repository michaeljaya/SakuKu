package com.txttitle.sakuku.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.local.KATEGORI_PEMASUKAN
import com.txttitle.sakuku.data.local.KATEGORI_PENGELUARAN
import com.txttitle.sakuku.data.local.TransactionEntity
import com.txttitle.sakuku.ui.components.EmptyStateCard
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary

@Composable
fun EditTransaksiScreen(
    existing: TransactionEntity?,
    isLoading: Boolean = false,
    onBack: () -> Unit,
    onSave: (
        existing: TransactionEntity,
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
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
                text = "Edit Transaksi",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (existing == null) {
            if (isLoading) {
                Box(modifier = Modifier.padding(16.dp)) {
                    com.txttitle.sakuku.ui.components.LoadingSkeletonCard()
                }
            } else {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "Transaksi tidak ditemukan",
                        description = "Data tidak tersedia untuk diedit.",
                        actionLabel = "Kembali",
                        onAction = onBack,
                    )
                }
            }
            return@Column
        }

        var tipe by remember(existing.id) { mutableStateOf(existing.tipe) }
        var judul by remember(existing.id) { mutableStateOf(existing.judul) }
        var nominalText by remember(existing.id) { mutableStateOf(existing.nominal.toString()) }
        var kategori by remember(existing.id) { mutableStateOf(existing.kategori) }
        var kantong by remember(existing.id) { mutableStateOf(existing.kantong) }
        var catatan by remember(existing.id) { mutableStateOf(existing.catatan ?: "") }
        var isPrioritas by remember(existing.id) { mutableStateOf(existing.isPrioritas) }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        var isSaving by remember { mutableStateOf(false) }

        val kategoriOptions = if (tipe == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN
        val saveInteraction = remember { MutableInteractionSource() }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                            placeholder = "Judul transaksi",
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
                                                existing,
                                                cleanJudul,
                                                nominalVal,
                                                tipe,
                                                if (kategori in kategoriOptions) kategori else kategoriOptions.first(),
                                                if (kantong in KANTONG_LIST) kantong else KANTONG_LIST.first(),
                                                catatan.trim().takeIf { it.isNotEmpty() },
                                                isPrioritas,
                                            )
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
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simpan Perubahan", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
