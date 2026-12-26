package com.txttitle.sakuku.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.txttitle.sakuku.R
import java.io.File
import com.txttitle.sakuku.ui.components.BudgetProgressBar
import com.txttitle.sakuku.ui.components.EmptyStateCard
import com.txttitle.sakuku.ui.components.ErrorBannerCard
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.LoadingSkeletonCard
import com.txttitle.sakuku.ui.components.PeriodFilterPill
import com.txttitle.sakuku.ui.components.PineHeroCard
import com.txttitle.sakuku.ui.components.RupiahAmountText
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.TransactionRowCard
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.components.rememberAnimatedLong
import com.txttitle.sakuku.ui.components.rememberTypewriterName
import com.txttitle.sakuku.ui.components.staggeredEntrance
import com.txttitle.sakuku.ui.navigation.MainUiState
import com.txttitle.sakuku.ui.theme.AmberOnPine
import com.txttitle.sakuku.ui.theme.ExpenseOnPine
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.OnPineMuted
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS

@Composable
fun BerandaScreen(
    state: MainUiState,
    bottomContentPadding: Dp = 136.dp,
    loadAvatarSignedUrl: suspend (String) -> String? = { null },
    onToggleHideBalance: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenPeriodPicker: () -> Unit,
    onSyncNow: () -> Unit,
    onNavigateRiwayat: () -> Unit,
    onNavigateCatat: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    val ext = LocalSakuKuColors.current
    var avatarModel by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(state.prefs.avatarLocalPath, state.prefs.avatarRemotePath) {
        val local = state.prefs.avatarLocalPath
        val remote = state.prefs.avatarRemotePath
        val localFile = local?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        if (localFile != null) {
            avatarModel = localFile
        } else {
            avatarModel = null
            if (!remote.isNullOrBlank()) {
                avatarModel = loadAvatarSignedUrl(remote)
            }
        }
    }
    val hide = state.prefs.hideBalance
    val displayName = state.prefs.displayName.ifBlank { "Pengguna" }
    val batas = state.prefs.batasPengeluaran
    val pakaiBatasKhusus = batas > 0L
    val acuan = if (pakaiBatasKhusus) batas else state.totalMasuk
    val persenDouble = when {
        acuan > 0L -> (state.totalKeluar.toDouble() / acuan.toDouble()) * 100.0
        state.totalKeluar > 0L -> 100.0
        else -> 0.0
    }
    val progressColor = when {
        persenDouble >= 100.0 -> ext.expense
        persenDouble > 80.0 -> ext.amber
        else -> ext.accent
    }
    val ketAnggaran = when {
        pakaiBatasKhusus && state.totalKeluar <= 0L -> "Belum ada pengeluaran dari batas ${FormatUtils.formatRp(batas)}."
        pakaiBatasKhusus && persenDouble >= 100.0 -> "Pengeluaran sudah mencapai batas ${FormatUtils.formatRp(batas)}."
        pakaiBatasKhusus && persenDouble > 80.0 -> "Mendekati batas pengeluaran ${FormatUtils.formatRp(batas)}."
        pakaiBatasKhusus -> "Pengeluaran aman di bawah batas ${FormatUtils.formatRp(batas)}."
        state.totalKeluar <= 0L -> "Belum ada pengeluaran tercatat."
        state.totalMasuk <= 0L -> "Belum ada pemasukan tercatat pada periode ini."
        persenDouble > 80.0 -> "Pengeluaran sudah melebihi 80% pemasukan."
        else -> "Pengeluaran masih di bawah pemasukan."
    }

    val animatedSaldo = rememberAnimatedLong(state.totalSaldo)
    val animatedMasuk = rememberAnimatedLong(state.totalMasuk)
    val animatedKeluar = rememberAnimatedLong(state.totalKeluar)
    val typedName = rememberTypewriterName(displayName)
    val cursorAlpha by animateFloatAsState(
        targetValue = if (typedName.showCursor) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "greetingCursorAlpha",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(4.dp, CircleShape, ambientColor = PineDeep.copy(alpha = 0.25f), spotColor = PineDeep.copy(alpha = 0.25f))
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(PinePrimary, PineDeep)))
                        .border(
                            width = 1.2.dp,
                            color = ext.pillBorder,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sakuku_launcher_fg),
                        contentDescription = "Avatar logo SakuKu",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.62f
                                scaleY = 1.62f
                            },
                    )
                    if (avatarModel != null) {
                        AsyncImage(
                            model = avatarModel,
                            contentDescription = "Foto profil $displayName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Halo, ${typedName.text}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        if (cursorAlpha > 0.01f) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(17.dp)
                                    .graphicsLayer { alpha = cursorAlpha }
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(ext.accent),
                            )
                        }
                    }
                    Text(
                        text = when {
                            state.isSyncing -> "Menyinkronkan..."
                            state.isLoggedIn && state.pendingSyncCount > 0 -> "${state.pendingSyncCount} menunggu sinkronisasi"
                            state.isLoggedIn -> "Tersinkronisasi"
                            else -> "Mode Offline"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )
                }
                val themeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .pressScale(themeInteraction, pressedScale = 0.88f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = themeInteraction,
                            indication = null,
                            onClick = onToggleDarkMode,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = ext.isDark,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                        label = "berandaThemeIcon",
                    ) { dark ->
                        Icon(
                            imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (dark) "Ubah ke mode terang" else "Ubah ke mode gelap",
                            tint = ext.accent,
                        )
                    }
                }
                IconButton(
                    onClick = onSyncNow,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = when {
                            state.isSyncing -> Icons.Rounded.Sync
                            state.syncError != null -> Icons.Rounded.CloudOff
                            state.isLoggedIn -> Icons.Rounded.CloudDone
                            else -> Icons.Rounded.Sync
                        },
                        contentDescription = "Sinkronisasi data",
                        tint = when {
                            state.syncError != null -> ext.expense
                            state.isLoggedIn -> ext.accent
                            else -> ext.textMuted
                        },
                    )
                }
            }
        }

        // Period glass filter pill (one of the 2 allowed glass chrome elements)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Ringkasan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                PeriodFilterPill(
                    label = state.selectedPeriod.label,
                    onClick = onOpenPeriodPicker,
                )
            }
        }

        // Compact inline sync status strip (R-27)
        if (state.syncError != null) {
            item {
                ErrorBannerCard(
                    message = state.syncError,
                    pendingCount = state.pendingSyncCount,
                    onRetry = onSyncNow,
                )
            }
        }

        // Hero Saldo Card (Pine Green gradient anchor)
        item {
            PineHeroCard(
                dark = ext.isDark,
                modifier = Modifier.staggeredEntrance(2),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (state.selectedPeriod.key == "ALL") "Total Saldo" else "Saldo ${state.selectedPeriod.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnPineMuted,
                        )
                        IconButton(
                            onClick = onToggleHideBalance,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = if (hide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (hide) "Tampilkan saldo" else "Sembunyikan saldo",
                                tint = OnPineMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = hide,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "saldoPrivacy",
                    ) { isHidden ->
                        RupiahAmountText(
                            prefix = if (animatedSaldo < 0 && !isHidden) "-Rp" else "Rp",
                            digits = if (isHidden) "••••••••" else FormatUtils.formatDigits(animatedSaldo),
                            color = Color.White,
                            prefixColor = OnPineMuted,
                            digitSize = 30.sp,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.16f)),
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Pemasukan", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hide) "+Rp ••••••" else "+Rp ${FormatUtils.formatDigits(animatedMasuk)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = LimeAccent,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Pengeluaran", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hide) "-Rp ••••••" else "-Rp ${FormatUtils.formatDigits(animatedKeluar)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = ExpenseOnPine,
                            )
                        }
                    }
                }
            }
        }

        // Quick Input Actions: Scan Struk, Suara, Manual
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickInputTile(
                    icon = Icons.Rounded.DocumentScanner,
                    label = "Scan Struk",
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenScan,
                )
                QuickInputTile(
                    icon = Icons.Rounded.Mic,
                    label = "Suara",
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVoice,
                )
                QuickInputTile(
                    icon = Icons.Rounded.Add,
                    label = "Catat",
                    highlighted = true,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateCatat,
                )
            }
        }

        // Budget progress card
        item {
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(4),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (pakaiBatasKhusus) "Batas Pengeluaran" else "Pemasukan Terpakai",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (hide) "••%" else FormatUtils.formatPercent(persenDouble),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                            color = progressColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BudgetProgressBar(
                        progress = (persenDouble / 100.0).toFloat(),
                        color = progressColor,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (hide) "Mode privasi aktif." else ketAnggaran,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )
                }
            }
        }

        // Quick metric row (2 concise real metrics from period data)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(5),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SakuKuCard(modifier = Modifier.weight(1f), cornerRadius = 14.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Total Transaksi", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${state.periodTransactions.size} catatan",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                SakuKuCard(modifier = Modifier.weight(1f), cornerRadius = 14.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Rata-rata Keluar", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hide) "Rp ••••••" else FormatUtils.formatRp(state.rataKeluar),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                            color = ext.metricAmber,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Recent Transactions Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .staggeredEntrance(6),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Transaksi Terbaru",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.accent,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onNavigateRiwayat)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                )
            }
        }

        when {
            state.isInitialLoading -> {
                item { LoadingSkeletonCard() }
            }
            state.periodTransactions.isEmpty() -> {
                item {
                    EmptyStateCard(
                        title = "Belum ada transaksi tercatat",
                        description = "Catat manual, scan struk belanja, atau ucapkan transaksi untuk mulai memantau kas periode ini.",
                        actionLabel = "Catat Transaksi Pertama",
                        onAction = onNavigateCatat,
                    )
                }
            }
            else -> {
                items(
                    items = state.periodTransactions.take(5),
                    key = { it.id },
                ) { tx ->
                    TransactionRowCard(
                        item = tx,
                        hideBalance = hide,
                        onClick = { onOpenDetail(tx.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickInputTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (highlighted) {
        Brush.verticalGradient(listOf(Color(0xFFCCF878), LimeAccent))
    } else {
        Brush.verticalGradient(listOf(ext.cardTop, ext.cardBottom))
    }
    val borderBrush = if (highlighted) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.50f), Color.Transparent))
    } else {
        Brush.verticalGradient(listOf(ext.cardBorderTop, ext.cardBorderBottom))
    }
    val fg = if (highlighted) PineDeep else MaterialTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .pressScale(interactionSource, pressedScale = 0.94f)
            .shadow(
                elevation = if (highlighted) 7.dp else 4.dp,
                shape = shape,
                ambientColor = if (highlighted) PineDeep.copy(alpha = 0.30f) else ext.shadowColor,
                spotColor = if (highlighted) PineDeep.copy(alpha = 0.35f) else ext.shadowColor,
            )
            .clip(shape)
            .background(bgBrush)
            .border(width = 0.6.dp, brush = borderBrush, shape = shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
            )
        }
    }
}
