package com.txttitle.sakuku.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.txttitle.sakuku.MainActivity
import com.txttitle.sakuku.QuickAddActivity
import com.txttitle.sakuku.SakuKuApplication
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class SakuKuWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as SakuKuApplication
        val repo = app.repository
        val allTx = runCatching { app.database.transactionDao().getAllVisible() }.getOrDefault(emptyList())
        val prefs = runCatching { repo.prefs.getCurrent() }.getOrNull()

        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val monthTxs = allTx.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.tanggalEpochMs }
            c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
        }

        val masuk = monthTxs.filter { it.tipe == "PEMASUKAN" }.sumOf { it.nominal }
        val keluar = monthTxs.filter { it.tipe == "PENGELUARAN" }.sumOf { it.nominal }
        val saldo = masuk - keluar
        val batas = prefs?.batasPengeluaran ?: 0L
        val hide = prefs?.hideBalance ?: false

        val acuan = if (batas > 0L) batas else masuk
        val persen = if (acuan > 0L) ((keluar.toDouble() / acuan.toDouble()) * 100.0).toInt().coerceIn(0, 999) else 0

        provideContent {
            WidgetContent(
                context = context,
                saldo = saldo,
                masuk = masuk,
                keluar = keluar,
                batas = batas,
                persen = persen,
                hideBalance = hide,
            )
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        saldo: Long,
        masuk: Long,
        keluar: Long,
        batas: Long,
        persen: Int,
        hideBalance: Boolean,
    ) {
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
        }
        val saldoText = when {
            hideBalance -> "Rp ••••••"
            saldo < 0 -> "-Rp ${nf.format(-saldo)}"
            else -> "Rp ${nf.format(saldo)}"
        }
        val badgeText = when {
            hideBalance -> "Privasi"
            batas > 0L -> "$persen% batas"
            else -> "$persen% terpakai"
        }
        val badgeFg = when {
            hideBalance -> Color(0xFFCFE5DC)
            persen >= 100 -> Color(0xFFFFBEB8)
            persen >= 80 -> Color(0xFFFCD34D)
            else -> Color(0xFFB8F255)
        }
        val summaryLine = when {
            hideBalance -> "Ketuk untuk buka"
            else -> "+Rp ${nf.format(masuk)}   -Rp ${nf.format(keluar)}"
        }

        val openMainIntent = Intent(context, MainActivity::class.java)
        val quickManualIntent = Intent(context, QuickAddActivity::class.java).apply {
            putExtra(QuickAddActivity.EXTRA_MODE, QuickAddActivity.MODE_MANUAL)
        }
        val quickScanIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("OPEN_ROUTE", "scan")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val quickVoiceIntent = Intent(context, QuickAddActivity::class.java).apply {
            putExtra(QuickAddActivity.EXTRA_MODE, QuickAddActivity.MODE_VOICE)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF0E4D3B))
                .cornerRadius(22.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Top bar: label + compact status pill
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openMainIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SakuKu • Bulan Ini",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFCFE5DC)),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Box(
                    modifier = GlanceModifier
                        .background(Color(0xFF0A382B))
                        .cornerRadius(99.dp)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = TextStyle(
                            color = ColorProvider(badgeFg),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Primary saldo + compact income/expense summary
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openMainIntent)),
            ) {
                Text(
                    text = saldoText,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = summaryLine,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFCFE5DC)),
                        fontSize = 11.sp,
                    ),
                )
            }

            // Flexible gap keeps actions neatly anchored without huge dead margins
            Spacer(modifier = GlanceModifier.defaultWeight())
            Spacer(modifier = GlanceModifier.height(10.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetActionPill(
                    label = "+ Catat",
                    bg = Color(0xFFB8F255),
                    fg = Color(0xFF0A382B),
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(quickManualIntent)),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                WidgetActionPill(
                    label = "Scan",
                    bg = Color(0xFF15634D),
                    fg = Color.White,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(quickScanIntent)),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                WidgetActionPill(
                    label = "Suara",
                    bg = Color(0xFF15634D),
                    fg = Color.White,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(quickVoiceIntent)),
                )
            }
        }
    }

    @Composable
    private fun WidgetActionPill(
        label: String,
        bg: Color,
        fg: Color,
        modifier: GlanceModifier,
    ) {
        Box(
            modifier = modifier
                .height(38.dp)
                .background(bg)
                .cornerRadius(99.dp)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = ColorProvider(fg),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}
