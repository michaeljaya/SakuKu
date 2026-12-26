package com.txttitle.sakuku.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.txttitle.sakuku.data.local.SyncState
import com.txttitle.sakuku.data.local.TransactionWithItems
import com.txttitle.sakuku.ui.components.CategoryIconBox
import com.txttitle.sakuku.ui.components.DeleteConfirmDialog
import com.txttitle.sakuku.ui.components.EmptyStateCard
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.StatusBadge
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.components.sourceIcon
import com.txttitle.sakuku.ui.components.sourceLabel
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import java.io.File

@Composable
fun DetailScreen(
    data: TransactionWithItems?,
    isLoading: Boolean = false,
    loadReceiptSignedUrl: suspend (String) -> String?,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalSakuKuColors.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showFullReceipt by remember { mutableStateOf(false) }
    var imageModel by remember { mutableStateOf<Any?>(null) }

    LaunchedEffect(data?.transaction?.receiptLocalPath, data?.transaction?.receiptRemotePath) {
        val localPath = data?.transaction?.receiptLocalPath
        val remotePath = data?.transaction?.receiptRemotePath
        val localFile = localPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        if (localFile != null) {
            imageModel = localFile
        } else {
            imageModel = null
            if (!remotePath.isNullOrBlank()) {
                imageModel = loadReceiptSignedUrl(remotePath)
            }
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
        }

        if (data == null) {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    com.txttitle.sakuku.ui.components.LoadingSkeletonCard()
                }
            } else {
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
                SakuKuCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CategoryIconBox(kategori = tx.kategori, size = 46.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.judul,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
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

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DetailInfoRow("Kategori", tx.kategori)
                                DetailInfoRow("Sumber Kantong", tx.kantong)
                                DetailInfoRow("Waktu Catat", FormatUtils.formatDateTime(tx.tanggalEpochMs))
                                if (!isIncome) {
                                    DetailInfoRow(
                                        "Status Prioritas",
                                        if (tx.isPrioritas) "Pengeluaran Prioritas" else "Pengeluaran Biasa",
                                    )
                                }
                            }

                            if (!tx.catatan.isNullOrBlank()) {
                                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Catatan",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textMuted,
                                    )
                                    Text(
                                        text = tx.catatan,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = ext.border)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CardActionIcon(
                                icon = Icons.Rounded.Share,
                                contentDescription = "Bagikan rincian transaksi",
                                tint = ext.accent,
                                modifier = Modifier.weight(1f),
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
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(ext.border),
                            )
                            CardActionIcon(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Edit transaksi",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                onClick = { onEdit(tx.id) },
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(ext.border),
                            )
                            CardActionIcon(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus transaksi",
                                tint = ext.expense,
                                modifier = Modifier.weight(1f),
                                onClick = { showDeleteDialog = true },
                            )
                        }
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Lampiran Struk",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                IconButton(
                                    onClick = { showFullReceipt = true },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ext.inputBg),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = "Lihat struk penuh",
                                        tint = ext.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            AsyncImage(
                                model = imageModel,
                                contentDescription = "Foto struk ${tx.judul}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = { showFullReceipt = true }),
                            )
                        }
                    }
                }
            }

        }

        if (showFullReceipt && imageModel != null) {
            FullScreenReceiptDialog(
                model = imageModel!!,
                title = tx.judul,
                onDismiss = { showFullReceipt = false },
            )
        }

        DeleteConfirmDialog(
            visible = showDeleteDialog,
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

@Composable
private fun FullScreenReceiptDialog(
    model: Any,
    title: String,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .onSizeChanged { containerSize = it },
        ) {
            AsyncImage(
                model = model,
                contentDescription = "Foto penuh struk $title",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            },
                        )
                    }
                    .pointerInput(containerSize) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            val maxX = ((containerSize.width * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                            val maxY = ((containerSize.height * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                            offset = if (newScale > 1.01f) {
                                Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + pan.y).coerceIn(-maxY, maxY),
                                )
                            } else {
                                Offset.Zero
                            }
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup pratinjau struk",
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun CardActionIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .pressScale(interactionSource, pressedScale = 0.90f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    val ext = LocalSakuKuColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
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
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}
