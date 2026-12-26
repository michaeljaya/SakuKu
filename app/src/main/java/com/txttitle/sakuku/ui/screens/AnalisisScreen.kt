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
import androidx.compose.foundation.layout.heightIn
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
import com.txttitle.sakuku.ui.theme.AmberOnPine
import com.txttitle.sakuku.ui.theme.ExpenseOnPine
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.OnPineMuted
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import java.util.Locale

private data class CategorySlice(
    val label: String,
    val amount: Long,
    val pct: Double,
    val color: Color,
)

@Composable
fun AnalisisScreen(
    state: MainUiState,
    bottomContentPadding: Dp = 136.dp,
    onOpenPeriodPicker: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onNavigateCatat: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val hide = state.prefs.hideBalance
    val txs = state.periodTransactions
    val totalOut = state.totalKeluar
    val totalIn = state.totalMasuk

    val analytics = remember(txs, totalOut, totalIn, ext.isDark) {
        val expenses = txs.filter { it.tipe == "PENGELUARAN" }
        val incomes = txs.filter { it.tipe == "PEMASUKAN" }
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
        val byWallet = expenses.groupBy { it.kantong }
            .mapValues { (_, items) -> items.sumOf { it.nominal } }
            .entries.sortedByDescending { it.value }
        val byIncome = incomes.groupBy { it.kategori }
            .mapValues { (_, items) -> items.sumOf { it.nominal } }
            .entries.sortedByDescending { it.value }
        val top3 = expenses.sortedByDescending { it.nominal }.take(3)
        val prioritasSum = expenses.filter { it.isPrioritas }.sumOf { it.nominal }
        Quadruple(slices, byWallet, byIncome, Triple(top3, prioritasSum, totalOut - prioritasSum))
    }

    val slices = analytics.first
    val byWallet = analytics.second
    val byIncome = analytics.third
    val (top3, prioritasSum, biasaSum) = analytics.fourth

    val animatedNet = rememberAnimatedLong(state.totalSaldo)
    val animatedIn = rememberAnimatedLong(totalIn)
    val animatedOut = rememberAnimatedLong(totalOut)
    val animatedAvgOut = rememberAnimatedLong(state.rataKeluar)

    // 0 = Donat, 1 = Batang, 2 = Pie, 3 = Daftar
    var chartMode by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Analisis",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                PeriodFilterPill(
                    label = state.selectedPeriod.shortLabel,
                    onClick = onOpenPeriodPicker,
                )
            }
        }

        // Ringkasan Arus Kas card matching the requested 2x2 V1 layout
        item {
            val netPrefix = when {
                animatedNet > 0L -> "+Rp "
                animatedNet < 0L -> "-Rp "
                else -> "Rp "
            }
            val netDigits = FormatUtils.formatDigits(animatedNet)
            PineHeroCard(
                dark = ext.isDark,
                modifier = Modifier.staggeredEntrance(1),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Ringkasan Arus Kas",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${txs.size} transaksi",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total Masuk", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (hide) "+Rp ••••••" else "+Rp ${FormatUtils.formatDigits(animatedIn)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                                color = LimeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Total Keluar", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (hide) "-Rp ••••••" else "-Rp ${FormatUtils.formatDigits(animatedOut)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                                color = ExpenseOnPine,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Arus Kas Bersih", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (hide) "Rp ••••••" else "$netPrefix$netDigits",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                                color = if (state.totalSaldo >= 0L) LimeAccent else ExpenseOnPine,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Rata-rata Keluar", style = MaterialTheme.typography.labelSmall, color = OnPineMuted)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (hide) "Rp ••••••" else "Rp ${FormatUtils.formatDigits(animatedAvgOut)} / transaksi",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                                color = AmberOnPine,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (txs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Belum ada transaksi",
                    description = "Catat transaksi pertama untuk melihat ringkasan pengeluaran pada periode ini.",
                    actionLabel = "Catat Transaksi",
                    onAction = onNavigateCatat,
                )
            }
            return@LazyColumn
        }

        // Compact Pengeluaran per Kategori card with side-by-side Donut/Pie
        item {
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(2),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Pengeluaran per Kategori",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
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
                            activeBgColor = { ext.accent },
                            activeTextColor = { ext.onAccent },
                            height = 38.dp,
                        )

                        AnimatedContent(
                            targetState = chartMode,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "chartModeSwitch",
                        ) { mode ->
                            when (mode) {
                                0 -> Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    CategoryDonutChart(slices = slices, totalOut = totalOut, hide = hide)
                                    CategoryLegendColumn(
                                        slices = slices.take(5),
                                        hide = hide,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CategoryBarChart(slices = slices, hide = hide)
                                    if (slices.size > 5) {
                                        HorizontalDivider(color = ext.border.copy(alpha = 0.4f))
                                        CategoryLegendColumn(slices = slices, hide = hide, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                                2 -> Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    CategoryPieChart(slices = slices, hide = hide)
                                    CategoryLegendColumn(
                                        slices = slices.take(5),
                                        hide = hide,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                else -> CategoryBarList(slices = slices, hide = hide)
                            }
                        }

                        if ((chartMode == 0 || chartMode == 2) && slices.size > 5) {
                            HorizontalDivider(color = ext.border.copy(alpha = 0.4f))
                            CategoryLegendColumn(slices = slices.drop(5), hide = hide, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        // Prioritas vs Biasa (compact)
        item {
            val prioPct = if (totalOut > 0L) (prioritasSum.toDouble() / totalOut.toDouble()) * 100.0 else 0.0
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(3),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Prioritas vs Biasa",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    BudgetProgressBar(
                        progress = (prioPct / 100.0).toFloat(),
                        color = ext.income,
                        height = 8.dp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Prioritas (${FormatUtils.formatPercent(prioPct)})", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(
                                text = if (hide) "Rp ••••" else FormatUtils.formatRp(prioritasSum),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR_NUMS),
                                color = ext.income,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val biasaPct = if (totalOut > 0L) (100.0 - prioPct).coerceAtLeast(0.0) else 0.0
                            Text("Biasa (${FormatUtils.formatPercent(biasaPct)})", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(
                                text = if (hide) "Rp ••••" else FormatUtils.formatRp(biasaSum),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR_NUMS),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Pengeluaran per Kantong
        item {
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(4),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Pengeluaran per Kantong",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (byWallet.isEmpty()) {
                        Text("Belum ada pengeluaran tercatat.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    } else {
                        byWallet.forEach { (wallet, sum) ->
                            val pct = if (totalOut > 0L) (sum.toDouble() / totalOut.toDouble()) * 100.0 else 0.0
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "$wallet (${FormatUtils.formatPercent(pct)})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (hide) "Rp ••••" else FormatUtils.formatRp(sum),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = TABULAR_NUMS,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                BudgetProgressBar(
                                    progress = (pct / 100.0).toFloat(),
                                    color = ext.info,
                                    height = 5.dp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top 3 Pengeluaran Terbesar
        item {
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(5),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "3 Pengeluaran Terbesar",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (top3.isEmpty()) {
                        Text("Belum ada pengeluaran tercatat.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    } else {
                        top3.forEachIndexed { idx, tx ->
                            val rowInteraction = remember { MutableInteractionSource() }
                            if (idx > 0) HorizontalDivider(color = ext.border.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressScale(rowInteraction, pressedScale = 0.98f)
                                    .clickable(interactionSource = rowInteraction, indication = null) { onOpenDetail(tx.id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.textMuted,
                                    modifier = Modifier.width(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.judul,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${tx.kategori} • ${tx.kantong}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = ext.textMuted,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (hide) "-Rp ••••" else FormatUtils.formatSignedRp(tx.nominal, tx.tipe),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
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

        // Sumber Pemasukan
        item {
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(6),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Sumber Pemasukan",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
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
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (hide) "+Rp ••••" else "+Rp ${FormatUtils.formatDigits(sum)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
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

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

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
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "donutSweep",
    )

    Box(
        modifier = Modifier.size(132.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 20.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            var startAngle = -90f
            val total = slices.sumOf { it.amount }.coerceAtLeast(1L).toFloat()

            drawArc(
                color = if (ext.isDark) Color(0xFF1A1E1C) else Color(0xFFEDF1EE),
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
                text = "Keluar",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = ext.textMuted,
            )
            Text(
                text = if (hide) "••••" else shortRupiah(totalOut),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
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
    val surfaceColor = MaterialTheme.colorScheme.surface
    var drawn by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) { drawn = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (drawn) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "pieSweep",
    )

    Box(
        modifier = Modifier.size(132.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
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
                        style = Stroke(width = 2.dp.toPx()),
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
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text("Privasi", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurface)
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
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "barGrowth",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 156.dp)
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height((104f * ratio.coerceAtLeast(0.06f)).dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(slice.color),
                )
                Spacer(modifier = Modifier.height(6.dp))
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slices.forEach { slice ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(slice.color),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${slice.label} (${FormatUtils.formatPercent(slice.pct)})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hide) "Rp ••••" else FormatUtils.formatRp(slice.amount),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                BudgetProgressBar(progress = (slice.pct / 100.0).toFloat(), color = slice.color, height = 5.dp)
            }
        }
    }
}

@Composable
private fun CategoryLegendColumn(
    slices: List<CategorySlice>,
    hide: Boolean,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSakuKuColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        slices.forEach { slice ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(slice.color),
                )
                Spacer(modifier = Modifier.width(7.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.label,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = FormatUtils.formatPercent(slice.pct),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = TABULAR_NUMS),
                        color = ext.textMuted,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hide) "••••" else shortRupiah(slice.amount),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun shortRupiah(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val sign = if (amount < 0L) "-" else ""
    return when {
        abs >= 999_950_000L -> "$sign${String.format(Locale.forLanguageTag("id-ID"), "%.1f", abs / 1_000_000_000.0).replace(",0", "")}M"
        abs >= 1_000_000L -> "$sign${String.format(Locale.forLanguageTag("id-ID"), "%.1f", abs / 1_000_000.0).replace(",0", "")}jt"
        abs >= 1_000L -> "$sign${abs / 1_000L}rb"
        else -> "${sign}Rp $abs"
    }
}

// Guaranteed distinct, high-contrast colors for EVERY expense category (zero collisions with Lainnya)
private fun categoryChartColor(kategori: String, index: Int, isDark: Boolean): Color = when (kategori) {
    "Makan & Minum" -> if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    "Transportasi" -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    "Belanja" -> if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
    "Tagihan" -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    "Kesehatan" -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    "Pendidikan" -> if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
    "Hiburan" -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    "Donasi & Sosial" -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    "Cicilan & Utang" -> if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
    "Perawatan" -> if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777)
    "Rumah Tangga" -> if (isDark) Color(0xFF22D3EE) else Color(0xFF0891B2)
    "Transfer" -> if (isDark) Color(0xFF4ADE80) else PinePrimary
    "Lainnya" -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    else -> {
        val fallbackLight = listOf(Color(0xFFEA580C), Color(0xFF0284C7), Color(0xFFE11D48), Color(0xFF059669), Color(0xFF7C3AED), Color(0xFFD97706))
        val fallbackDark = listOf(Color(0xFFFB923C), Color(0xFF38BDF8), Color(0xFFFB7185), Color(0xFF34D399), Color(0xFFA78BFA), Color(0xFFFBBF24))
        if (isDark) fallbackDark[index % fallbackDark.size] else fallbackLight[index % fallbackLight.size]
    }
}
