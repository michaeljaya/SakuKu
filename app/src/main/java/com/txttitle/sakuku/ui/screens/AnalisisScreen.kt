package com.txttitle.sakuku.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txttitle.sakuku.ui.components.BudgetProgressBar
import com.txttitle.sakuku.ui.components.EmptyStateCard
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.PeriodFilterPill
import com.txttitle.sakuku.ui.components.PineHeroCard
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.SlidingSegmentedControl
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.components.rememberAnimatedLong
import com.txttitle.sakuku.ui.components.staggeredEntrance
import com.txttitle.sakuku.ui.navigation.MainUiState
import com.txttitle.sakuku.ui.theme.AmberLight
import com.txttitle.sakuku.ui.theme.AmberOnPine
import com.txttitle.sakuku.ui.theme.ExpenseOnPine
import com.txttitle.sakuku.ui.theme.IncomeLight
import com.txttitle.sakuku.ui.theme.InfoLight
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.OnPineMuted
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

private data class CategorySlice(
    val label: String,
    val amount: Long,
    val pct: Double,
    val color: Color,
)

@Composable
fun AnalisisScreen(
    state: MainUiState,
    hazeState: HazeState,
    bottomContentPadding: Dp = 140.dp,
    onOpenPeriodPicker: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onNavigateCatat: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val hide = state.prefs.hideBalance
    val txs = state.periodTransactions
    val expenses = txs.filter { it.tipe == "PENGELUARAN" }
    val incomes = txs.filter { it.tipe == "PEMASUKAN" }
    val totalOut = state.totalKeluar
    val totalIn = state.totalMasuk
    val animatedNet = rememberAnimatedLong(state.totalSaldo)
    val animatedIn = rememberAnimatedLong(totalIn)
    val animatedAvgOut = rememberAnimatedLong(state.rataKeluar)

    // 0 = Donat, 1 = Batang, 2 = Pie, 3 = Daftar
    var chartMode by remember { mutableIntStateOf(0) }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Analisis Keuangan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Visualisasi arus kas dan sebaran transaksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )
                }
                PeriodFilterPill(
                    label = state.selectedPeriod.shortLabel,
                    onClick = onOpenPeriodPicker,
                )
            }
        }

        // Card 1: Ringkasan Arus Kas (Pine Hero + income vs expense ratio bar)
        item {
            PineHeroCard(
                dark = ext.isDark,
                modifier = Modifier.staggeredEntrance(1),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Ringkasan Arus Kas",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(PineDeep.copy(alpha = 0.72f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${txs.size} transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnPineMuted,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Arus Kas Bersih",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnPineMuted,
                    )
                    Text(
                        text = if (hide) "Rp ••••••" else FormatUtils.formatRp(animatedNet),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = if (state.totalSaldo >= 0L) LimeAccent else ExpenseOnPine,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val cashflowSum = (totalIn + totalOut).coerceAtLeast(1L)
                    val inRatio by animateFloatAsState(
                        targetValue = if (totalIn + totalOut == 0L) 0.5f else totalIn.toFloat() / cashflowSum.toFloat(),
                        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                        label = "cashflowRatio",
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(9999.dp))
                            .background(ExpenseOnPine.copy(alpha = 0.85f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(inRatio.coerceIn(0f, 1f))
                                .height(6.dp)
                                .background(LimeAccent),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Pemasukan", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Text(
                                text = if (hide) "+Rp ••••••" else "+Rp ${FormatUtils.formatDigits(animatedIn)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = LimeAccent,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Rata-rata Keluar", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Text(
                                text = if (hide) "Rp ••••••" else FormatUtils.formatRp(animatedAvgOut),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = AmberOnPine,
                            )
                        }
                    }
                }
            }
        }

        if (txs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Belum ada data untuk dianalisis",
                    description = "Tambahkan transaksi di periode ini agar grafik batang, donat, pie, dan ringkasan muncul.",
                    actionLabel = "Catat Transaksi",
                    onAction = onNavigateCatat,
                )
            }
            return@LazyColumn
        }

        // Card 2: Interactive Pengeluaran per Kategori (Donat / Batang / Pie / Daftar)
        item {
            val slices = expenses.groupBy { it.kategori }
                .mapValues { (_, items) -> items.sumOf { it.nominal } }
                .entries.sortedByDescending { it.value }
                .mapIndexed { idx, (kat, sum) ->
                    CategorySlice(
                        label = kat,
                        amount = sum,
                        pct = if (totalOut > 0L) (sum.toDouble() / totalOut.toDouble()) * 100.0 else 0.0,
                        color = categoryChartColor(kat, idx, ext.isDark),
                    )
                }

            SakuKuCard(
                cornerRadius = 20.dp,
                modifier = Modifier.staggeredEntrance(2),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Pengeluaran per Kategori",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (slices.isEmpty()) {
                        Text(
                            text = "Belum ada pengeluaran di periode ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted,
                        )
                    } else {
                        SlidingSegmentedControl(
                            options = listOf("Donat", "Batang", "Pie", "Daftar"),
                            selectedIndex = chartMode,
                            onSelect = { chartMode = it },
                            height = 40.dp,
                        )

                        AnimatedContent(
                            targetState = chartMode,
                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                            label = "chartModeSwitch",
                        ) { mode ->
                            when (mode) {
                                0 -> CategoryDonutChart(slices = slices, totalOut = totalOut, hide = hide)
                                1 -> CategoryBarChart(slices = slices, hide = hide)
                                2 -> CategoryPieChart(slices = slices, hide = hide)
                                else -> CategoryBarList(slices = slices, hide = hide)
                            }
                        }

                        if (chartMode != 3) {
                            HorizontalDivider(color = ext.border.copy(alpha = 0.45f))
                            CategoryLegendGrid(slices = slices, hide = hide)
                        }
                    }
                }
            }
        }

        // Card 3: Prioritas vs Biasa
        item {
            val prioritasSum = expenses.filter { it.isPrioritas }.sumOf { it.nominal }
            val biasaSum = totalOut - prioritasSum
            val prioPct = if (totalOut > 0L) (prioritasSum.toDouble() / totalOut.toDouble()) * 100.0 else 0.0

            SakuKuCard(
                cornerRadius = 20.dp,
                modifier = Modifier.staggeredEntrance(3),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Prioritas vs Biasa",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    BudgetProgressBar(
                        progress = (prioPct / 100.0).toFloat(),
                        color = if (ext.isDark) LimeAccent else PinePrimary,
                        height = 12.dp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Prioritas (${FormatUtils.formatPercent(prioPct)})", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(
                                text = if (hide) "Rp ••••••" else FormatUtils.formatRp(prioritasSum),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = if (ext.isDark) LimeAccent else PinePrimary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Biasa (${FormatUtils.formatPercent(100.0 - prioPct)})", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(
                                text = if (hide) "Rp ••••••" else FormatUtils.formatRp(biasaSum),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Card 4: Pengeluaran per Kantong (with mini bars)
        item {
            val byWallet = expenses.groupBy { it.kantong }
                .mapValues { (_, items) -> items.sumOf { it.nominal } }
                .entries.sortedByDescending { it.value }

            SakuKuCard(
                cornerRadius = 20.dp,
                modifier = Modifier.staggeredEntrance(4),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Pengeluaran per Kantong",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (byWallet.isEmpty()) {
                        Text("Belum ada pengeluaran tercatat.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    } else {
                        byWallet.forEach { (wallet, sum) ->
                            val pct = if (totalOut > 0L) (sum.toDouble() / totalOut.toDouble()) * 100.0 else 0.0
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "$wallet (${FormatUtils.formatPercent(pct)})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (hide) "Rp ••••••" else FormatUtils.formatRp(sum),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = TABULAR_NUMS,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                BudgetProgressBar(
                                    progress = (pct / 100.0).toFloat(),
                                    color = if (ext.isDark) Color(0xFF38BDF8) else InfoLight,
                                    height = 6.dp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 5: Top 3 Pengeluaran Terbesar
        item {
            val top3 = expenses.sortedByDescending { it.nominal }.take(3)
            SakuKuCard(
                cornerRadius = 20.dp,
                modifier = Modifier.staggeredEntrance(5),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "3 Pengeluaran Terbesar",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (top3.isEmpty()) {
                        Text("Belum ada pengeluaran tercatat.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    } else {
                        top3.forEachIndexed { idx, tx ->
                            val rowInteraction = remember { MutableInteractionSource() }
                            if (idx > 0) HorizontalDivider(color = ext.border.copy(alpha = 0.45f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressScale(rowInteraction, pressedScale = 0.98f)
                                    .clickable(interactionSource = rowInteraction, indication = null) { onOpenDetail(tx.id) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ext.textMuted,
                                    modifier = Modifier.width(24.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.judul,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${tx.kategori} • ${tx.kantong}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textMuted,
                                    )
                                }
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (hide) "-Rp ••••••" else FormatUtils.formatSignedRp(tx.nominal, tx.tipe),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = ext.expense,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 6: Sumber Pemasukan
        item {
            val byIncome = incomes.groupBy { it.kategori }
                .mapValues { (_, items) -> items.sumOf { it.nominal } }
                .entries.sortedByDescending { it.value }

            SakuKuCard(
                cornerRadius = 20.dp,
                modifier = Modifier.staggeredEntrance(6),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Sumber Pemasukan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (byIncome.isEmpty()) {
                        Text("Belum ada pemasukan tercatat.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    } else {
                        byIncome.forEach { (kat, sum) ->
                            val pct = if (totalIn > 0L) (sum.toDouble() / totalIn.toDouble()) * 100.0 else 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$kat (${FormatUtils.formatPercent(pct)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (hide) "+Rp ••••••" else "+Rp ${FormatUtils.formatDigits(sum)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = ext.income,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    slices: List<CategorySlice>,
    totalOut: Long,
    hide: Boolean,
) {
    val ext = LocalSakuKuColors.current
    var drawn by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) { drawn = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (drawn) 1f else 0f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "donutSweep",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(184.dp)) {
            val strokePx = 28.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            var startAngle = -90f
            val total = slices.sumOf { it.amount }.coerceAtLeast(1L).toFloat()

            // Subtle empty ring base
            drawArc(
                color = if (ext.isDark) Color(0xFF1F2D27) else Color(0xFFEDF1EE),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx),
            )

            slices.forEach { slice ->
                val rawSweep = (slice.amount.toFloat() / total) * 360f * sweepScale
                val gap = if (slices.size > 1) 3f else 0f
                if (rawSweep > gap) {
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle + gap / 2f,
                        sweepAngle = (rawSweep - gap).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                    )
                }
                startAngle += rawSweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Total Keluar",
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted,
            )
            Text(
                text = if (hide) "••••••" else shortRupiah(totalOut),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CategoryPieChart(
    slices: List<CategorySlice>,
    hide: Boolean,
) {
    val surfaceColor = if (LocalSakuKuColors.current.isDark) Color(0xFF141F1A) else Color.White
    var drawn by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) { drawn = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (drawn) 1f else 0f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "pieSweep",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(184.dp)) {
            var startAngle = -90f
            val total = slices.sumOf { it.amount }.coerceAtLeast(1L).toFloat()
            slices.forEach { slice ->
                val sweep = (slice.amount.toFloat() / total) * 360f * sweepScale
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                )
                if (slices.size > 1) {
                    drawArc(
                        color = surfaceColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
                startAngle += sweep
            }
        }
        if (hide) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(surfaceColor.copy(alpha = 0.85f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text("Mode Privasi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun CategoryBarChart(
    slices: List<CategorySlice>,
    hide: Boolean,
) {
    val ext = LocalSakuKuColors.current
    val maxVal = slices.maxOfOrNull { it.amount }?.coerceAtLeast(1L) ?: 1L
    var grown by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) { grown = true }
    val growth by animateFloatAsState(
        targetValue = if (grown) 1f else 0f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "barGrowth",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        slices.take(6).forEach { slice ->
            val ratio = (slice.amount.toFloat() / maxVal.toFloat()) * growth
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = if (hide) "••" else shortRupiah(slice.amount),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = TABULAR_NUMS),
                    color = ext.textMuted,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height((140f * ratio.coerceAtLeast(0.05f)).dp)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(slice.color),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = slice.label.split(" ").first(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CategoryBarList(
    slices: List<CategorySlice>,
    hide: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        slices.forEach { slice ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${slice.label} (${FormatUtils.formatPercent(slice.pct)})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (hide) "Rp ••••••" else FormatUtils.formatRp(slice.amount),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                BudgetProgressBar(progress = (slice.pct / 100.0).toFloat(), color = slice.color)
            }
        }
    }
}

@Composable
private fun CategoryLegendGrid(
    slices: List<CategorySlice>,
    hide: Boolean,
) {
    val ext = LocalSakuKuColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slices.forEach { slice ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(slice.color),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = slice.label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = FormatUtils.formatPercent(slice.pct),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                    color = ext.textMuted,
                    modifier = Modifier.padding(end = 10.dp),
                )
                Text(
                    text = if (hide) "Rp ••••" else FormatUtils.formatRp(slice.amount),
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

private fun shortRupiah(amount: Long): String = when {
    amount >= 1_000_000_000L -> "${FormatUtils.formatPercent(amount / 1_000_000_000.0).removeSuffix("%")}M"
    amount >= 1_000_000L -> "${String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", amount / 1_000_000.0).replace(",0", "")}jt"
    amount >= 1_000L -> "${amount / 1_000L}rb"
    else -> "Rp $amount"
}

private fun categoryChartColor(kategori: String, index: Int, isDark: Boolean): Color = when (kategori) {
    "Makan & Minum" -> if (isDark) LimeAccent else PinePrimary
    "Transportasi" -> if (isDark) Color(0xFF38BDF8) else InfoLight
    "Tagihan" -> if (isDark) Color(0xFFFBBF24) else AmberLight
    "Belanja" -> if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C)
    "Kesehatan" -> if (isDark) Color(0xFF4ADE80) else IncomeLight
    else -> when (index % 3) {
        0 -> if (isDark) LimeAccent else PinePrimary
        1 -> if (isDark) Color(0xFF38BDF8) else InfoLight
        else -> if (isDark) Color(0xFFFBBF24) else AmberLight
    }
}
