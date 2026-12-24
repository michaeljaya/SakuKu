package com.txttitle.sakuku.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.txttitle.sakuku.data.local.SyncState
import com.txttitle.sakuku.data.local.TransactionWithItems
import com.txttitle.sakuku.ui.components.CategoryIconBox
import com.txttitle.sakuku.ui.components.DeleteConfirmDialog
import com.txttitle.sakuku.ui.components.EmptyStateCard
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.StatusBadge
import com.txttitle.sakuku.ui.components.sourceIcon
import com.txttitle.sakuku.ui.components.sourceLabel
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.SakuKuRadius
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import java.io.File

@Composable
fun DetailScreen(
    data: TransactionWithItems?,
    loadReceiptSignedUrl: suspend (String) -> String?,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalSakuKuColors.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var imageModel by remember { mutableStateOf<Any?>(null) }

    LaunchedEffect(data?.transaction?.receiptLocalPath, data?.transaction?.receiptRemotePath) {
        val localPath = data?.transaction?.receiptLocalPath
        val remotePath = data?.transaction?.receiptRemotePath
        imageModel = when {
            !localPath.isNullOrBlank() && File(localPath).exists() -> File(localPath)
            !remotePath.isNullOrBlank() -> loadReceiptSignedUrl(remotePath)
            else -> null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top bar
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
                text = "Detail Catatan Kas",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (data != null) {
                IconButton(
                    onClick = { onEdit(data.transaction.id) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit transaksi",
                        tint = if (ext.isDark) LimeAccent else PinePrimary,
                    )
                }
            }
        }

        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                EmptyStateCard(
                    title = "Transaksi tidak ditemukan",
                    description = "Catatan ini mungkin sudah dihapus atau belum tersedia di perangkat.",
                    actionLabel = "Kembali",
                    onAction = onBack,
                )
            }
            return@Column
        }

        val tx = data.transaction
        val isIncome = tx.tipe == "PEMASUKAN"
        val amountColor = if (isIncome) ext.income else ext.expense
        val formattedSigned = FormatUtils.formatSignedRp(tx.nominal, tx.tipe)
        val srcTag = sourceLabel(tx.source)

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
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CategoryIconBox(kategori = tx.kategori, size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.judul,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(
                                        label = if (isIncome) "Pemasukan" else "Pengeluaran",
                                        bgColor = if (isIncome) ext.incomeBg else ext.expenseBg,
                                        textColor = amountColor,
                                    )
                                    if (srcTag != null) {
                                        StatusBadge(
                                            label = srcTag,
                                            bgColor = ext.infoBg,
                                            textColor = ext.info,
                                            icon = sourceIcon(tx.source),
                                        )
                                    }
                                    if (tx.syncState == SyncState.PENDING_UPSERT) {
                                        StatusBadge(
                                            label = "Belum Sinkron",
                                            bgColor = ext.amberBg,
                                            textColor = ext.amber,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = formattedSigned,
                            style = MaterialTheme.typography.displaySmall.copy(
                                color = amountColor,
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )

                        HorizontalDivider(color = ext.border)

                        DetailInfoRow("Kategori", tx.kategori)
                        DetailInfoRow("Sumber Kantong", tx.kantong)
                        DetailInfoRow("Waktu Catat", FormatUtils.formatDateTime(tx.tanggalEpochMs))
                        if (!isIncome) {
                            DetailInfoRow("Status Prioritas", if (tx.isPrioritas) "Pengeluaran Prioritas" else "Pengeluaran Biasa")
                        }
                        DetailInfoRow("Catatan", tx.catatan ?: "-")
                    }
                }
            }

            if (data.items.isNotEmpty()) {
                item {
                    SakuKuCard(cornerRadius = 18.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Rincian Item Struk (${data.items.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            HorizontalDivider(color = ext.border)
                            data.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.nama,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${item.qty.toInt().takeIf { it.toDouble() == item.qty } ?: item.qty} x ${FormatUtils.formatRp(item.harga)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.textMuted,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = FormatUtils.formatRp(item.subtotal),
                                        style = MaterialTheme.typography.bodyMedium.copy(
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

            if (imageModel != null) {
                item {
                    SakuKuCard(cornerRadius = 18.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Lampiran Struk",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            AsyncImage(
                                model = imageModel,
                                contentDescription = "Foto struk ${tx.judul}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val shareText = buildString {
                                appendLine("SakuKu - Rincian Transaksi")
                                appendLine("Judul: ${tx.judul}")
                                appendLine("Jenis: ${if (isIncome) "Pemasukan" else "Pengeluaran"}")
                                appendLine("Nominal: $formattedSigned")
                                appendLine("Kategori: ${tx.kategori}")
                                appendLine("Kantong: ${tx.kantong}")
                                appendLine("Waktu: ${FormatUtils.formatDateTime(tx.tanggalEpochMs)}")
                                if (!tx.catatan.isNullOrBlank()) appendLine("Catatan: ${tx.catatan}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText.trim())
                            }
                            context.startActivity(Intent.createChooser(intent, "Bagikan Rincian Transaksi"))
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
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bagikan Rincian", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { onEdit(tx.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(SakuKuRadius.Lg),
                        border = BorderStroke(1.dp, ext.borderControl),
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Edit Transaksi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(SakuKuRadius.Lg),
                        border = BorderStroke(1.dp, ext.expense.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = ext.expense,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Hapus Catatan Ini",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.expense,
                        )
                    }
                }
            }
        }

        if (showDeleteDialog) {
            DeleteConfirmDialog(
                judul = tx.judul,
                formattedAmount = formattedSigned,
                onDismiss = { showDeleteDialog = false },
                onConfirm = {
                    showDeleteDialog = false
                    onDelete(tx.id)
                },
            )
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    val ext = LocalSakuKuColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ext.textMuted,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
