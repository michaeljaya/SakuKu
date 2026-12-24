package com.txttitle.sakuku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.txttitle.sakuku.ui.components.EmptyStateCard
import com.txttitle.sakuku.ui.components.ModernTextField
import com.txttitle.sakuku.ui.components.PeriodFilterPill
import com.txttitle.sakuku.ui.components.SlidingSegmentedControl
import com.txttitle.sakuku.ui.components.TransactionRowCard
import com.txttitle.sakuku.ui.components.staggeredEntrance
import com.txttitle.sakuku.ui.navigation.MainUiState
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun RiwayatScreen(
    state: MainUiState,
    hazeState: HazeState,
    bottomContentPadding: Dp = 136.dp,
    onOpenPeriodPicker: () -> Unit,
    onNavigateCatat: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    val ext = LocalSakuKuColors.current
    var query by remember { mutableStateOf("") }
    var filterTipe by remember { mutableStateOf("SEMUA") }

    val filtered = remember(state.periodTransactions, query, filterTipe) {
        state.periodTransactions.filter { tx ->
            val matchType = filterTipe == "SEMUA" || tx.tipe == filterTipe
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                tx.judul.lowercase().contains(q) ||
                tx.kategori.lowercase().contains(q) ||
                tx.kantong.lowercase().contains(q)
            matchType && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .hazeSource(hazeState)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Riwayat Transaksi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                PeriodFilterPill(
                    label = state.selectedPeriod.shortLabel,
                    onClick = onOpenPeriodPicker,
                )
            }
        }

        item {
            ModernTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Cari judul, kategori, atau kantong...",
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.staggeredEntrance(1),
                trailingContent = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian", tint = ext.textMuted)
                        }
                    }
                } else {
                    null
                },
            )
        }

        item {
            val allCount = state.periodTransactions.size
            val outCount = state.periodTransactions.count { it.tipe == "PENGELUARAN" }
            val inCount = state.periodTransactions.count { it.tipe == "PEMASUKAN" }
            val selectedIndex = when (filterTipe) {
                "PENGELUARAN" -> 1
                "PEMASUKAN" -> 2
                else -> 0
            }
            SlidingSegmentedControl(
                options = listOf("Semua ($allCount)", "Keluar ($outCount)", "Masuk ($inCount)"),
                selectedIndex = selectedIndex,
                onSelect = { idx ->
                    filterTipe = when (idx) {
                        1 -> "PENGELUARAN"
                        2 -> "PEMASUKAN"
                        else -> "SEMUA"
                    }
                },
                activeBgColor = { idx ->
                    when {
                        idx == 1 -> ext.expenseBg
                        idx == 2 -> ext.incomeBg
                        ext.isDark -> LimeAccent
                        else -> PinePrimary
                    }
                },
                activeTextColor = { idx ->
                    when {
                        idx == 1 -> ext.expense
                        idx == 2 -> ext.income
                        ext.isDark -> PineDeep
                        else -> Color.White
                    }
                },
                height = 44.dp,
                modifier = Modifier.staggeredEntrance(2),
            )
        }

        if (filtered.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                EmptyStateCard(
                    title = if (query.isNotBlank() || filterTipe != "SEMUA") {
                        "Tidak ada transaksi cocok"
                    } else {
                        "Belum Ada Transaksi"
                    },
                    description = if (query.isNotBlank() || filterTipe != "SEMUA") {
                        "Coba ubah kata kunci pencarian, filter tipe, atau pilih periode lain."
                    } else {
                        "Tambahkan transaksi manual, scan struk, atau suara untuk mulai mengisi riwayat."
                    },
                    actionLabel = if (query.isBlank() && filterTipe == "SEMUA") "Catat Transaksi" else null,
                    onAction = if (query.isBlank() && filterTipe == "SEMUA") onNavigateCatat else null,
                )
            }
        } else {
            itemsIndexed(items = filtered, key = { _, it -> it.id }) { idx, tx ->
                TransactionRowCard(
                    item = tx,
                    hideBalance = state.prefs.hideBalance,
                    onClick = { onOpenDetail(tx.id) },
                    modifier = Modifier.staggeredEntrance((idx + 3).coerceAtMost(8)),
                )
            }
        }
    }
}
