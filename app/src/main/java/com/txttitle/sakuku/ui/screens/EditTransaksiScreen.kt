package com.txttitle.sakuku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedButton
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
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.SakuKuRadius

@Composable
fun EditTransaksiScreen(
    existing: TransactionEntity?,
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
            .navigationBarsPadding(),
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
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    title = "Transaksi tidak ditemukan",
                    description = "Data tidak tersedia untuk diedit.",
                    actionLabel = "Kembali",
                    onAction = onBack,
                )
            }
            return@Column
        }

        var tipe by remember(existing.id) { mutableStateOf(existing.tipe) }
        var judul by remember(existing.id) { mutableStateOf(existing.judul) }
        var nominalText by remember(existing.id) { mutableStateOf(FormatUtils.formatDigits(existing.nominal)) }
        var kategori by remember(existing.id) { mutableStateOf(existing.kategori) }
        var kantong by remember(existing.id) { mutableStateOf(existing.kantong) }
        var catatan by remember(existing.id) { mutableStateOf(existing.catatan ?: "") }
        var isPrioritas by remember(existing.id) { mutableStateOf(existing.isPrioritas) }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        val kategoriOptions = if (tipe == "PENGELUARAN") KATEGORI_PENGELUARAN else KATEGORI_PEMASUKAN

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SakuKuCard(cornerRadius = 18.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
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
                            placeholder = "Judul transaksi",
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

                        LabeledDropdownField(
                            label = "Kategori",
                            selected = if (kategori in kategoriOptions) kategori else kategoriOptions.first(),
                            options = kategoriOptions,
                            onSelect = { kategori = it },
                        )

                        LabeledDropdownField(
                            label = "Sumber Kantong / Rekening",
                            selected = if (kantong in KANTONG_LIST) kantong else KANTONG_LIST.first(),
                            options = KANTONG_LIST,
                            onSelect = { kantong = it },
                        )

                        LabeledFormField(
                            label = "Catatan Tambahan",
                            value = catatan,
                            placeholder = "Keterangan tambahan (opsional)",
                            singleLine = false,
                            onValueChange = { catatan = it.take(240) },
                        )

                        if (tipe == "PENGELUARAN") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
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
                                Text(
                                    text = "Pengeluaran prioritas",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        if (errorMsg != null) {
                            Text(
                                text = errorMsg!!,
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
                                    else -> onSave(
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
                            },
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
                            Text("Simpan Perubahan", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(SakuKuRadius.Lg),
                            border = BorderStroke(1.dp, ext.borderControl),
                        ) {
                            Text("Batal", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}
