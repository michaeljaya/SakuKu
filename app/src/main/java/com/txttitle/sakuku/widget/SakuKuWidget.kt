package com.txttitle.sakuku.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.txttitle.sakuku.MainActivity
import com.txttitle.sakuku.QuickAddActivity
import com.txttitle.sakuku.R
import com.txttitle.sakuku.SakuKuApplication
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

internal val WIDGET_SIZE_1ROW = DpSize(250.dp, 52.dp)
internal val WIDGET_SIZE_2ROW = DpSize(250.dp, 104.dp)

internal data class WidgetSnapshot(
    val saldo: Long,
    val masuk: Long,
    val keluar: Long,
    val batas: Long,
    val persen: Int,
    val hideBalance: Boolean,
)

internal suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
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
    val batas = prefs?.batasPengeluaran ?: 0L
    val acuan = if (batas > 0L) batas else masuk
    val persen = if (acuan > 0L) {
        ((keluar.toDouble() / acuan.toDouble()) * 100.0).toInt().coerceIn(0, 999)
    } else {
        0
    }
    return WidgetSnapshot(
        saldo = masuk - keluar,
        masuk = masuk,
        keluar = keluar,
        batas = batas,
        persen = persen,
        hideBalance = prefs?.hideBalance ?: false,
    )
}

@Composable
internal fun SakuKuResponsiveWidget(
    context: Context,
    snapshot: WidgetSnapshot,
    isLiquidGlass: Boolean,
    forceCompact: Boolean = false,
) {
    val size = LocalSize.current
    if (forceCompact || size.height < 90.dp) {
        SakuKuWidgetRowCard(
            context = context,
            snapshot = snapshot,
            isLiquidGlass = isLiquidGlass,
        )
    } else {
        SakuKuWidgetCard(
            context = context,
            snapshot = snapshot,
            isLiquidGlass = isLiquidGlass,
        )
    }
}

@Composable
internal fun SakuKuWidgetRowCard(
    context: Context,
    snapshot: WidgetSnapshot,
    isLiquidGlass: Boolean,
) {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
        maximumFractionDigits = 0
    }
    val saldoText = when {
        snapshot.hideBalance -> "Rp ••••••"
        snapshot.saldo < 0 -> "-Rp ${nf.format(-snapshot.saldo)}"
        else -> "Rp ${nf.format(snapshot.saldo)}"
    }
    val mutedText = Color(0xFFDCEEE7)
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

    val cardBg = if (isLiquidGlass) R.drawable.bg_widget_liquid_glass else R.drawable.bg_widget_classic
    val secondaryPillBg = if (isLiquidGlass) R.drawable.bg_widget_glass_pill else R.drawable.bg_widget_pine_pill

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(cardBg))
            .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(actionStartActivity(openMainIntent)),
        ) {
            Text(
                text = if (snapshot.hideBalance) "SakuKu • Privasi" else "SakuKu",
                style = TextStyle(
                    color = ColorProvider(mutedText),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Text(
                text = saldoText,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }

        Box(
            modifier = GlanceModifier
                .size(38.dp)
                .background(ImageProvider(R.drawable.bg_widget_glass_badge))
                .clickable(actionRunCallback<ToggleWidgetPrivacyAction>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(
                    if (snapshot.hideBalance) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_open,
                ),
                contentDescription = if (snapshot.hideBalance) "Tampilkan nominal" else "Sembunyikan nominal",
                colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
                modifier = GlanceModifier.size(18.dp),
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        Box(
            modifier = GlanceModifier
                .size(38.dp)
                .background(ImageProvider(R.drawable.bg_widget_lime_pill))
                .clickable(actionStartActivity(quickManualIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_add),
                contentDescription = "Catat cepat",
                modifier = GlanceModifier.size(18.dp),
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .background(ImageProvider(secondaryPillBg))
                .clickable(actionStartActivity(quickScanIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_scan),
                contentDescription = "Scan struk",
                modifier = GlanceModifier.size(16.dp),
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .background(ImageProvider(secondaryPillBg))
                .clickable(actionStartActivity(quickVoiceIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_mic),
                contentDescription = "Input suara",
                modifier = GlanceModifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun SakuKuWidgetCard(
    context: Context,
    snapshot: WidgetSnapshot,
    isLiquidGlass: Boolean,
) {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
        maximumFractionDigits = 0
    }
    val saldoPrefix = when {
        snapshot.hideBalance -> "Rp"
        snapshot.saldo < 0 -> "-Rp"
        else -> "Rp"
    }
    val saldoDigits = when {
        snapshot.hideBalance -> "••••••••"
        snapshot.saldo < 0 -> nf.format(-snapshot.saldo)
        else -> nf.format(snapshot.saldo)
    }
    val badgeText = when {
        snapshot.hideBalance -> "Privasi"
        snapshot.batas > 0L -> "${snapshot.persen}% batas"
        snapshot.masuk == 0L && snapshot.keluar > 0L -> "Pengeluaran"
        snapshot.masuk == 0L && snapshot.keluar == 0L -> "Bulan Ini"
        else -> "${snapshot.persen}% terpakai"
    }
    val badgeFg = when {
        snapshot.hideBalance -> Color(0xFFDCEEE7)
        snapshot.batas == 0L && snapshot.masuk == 0L && snapshot.keluar > 0L -> Color(0xFFFFDAD6)
        snapshot.batas == 0L && snapshot.masuk == 0L -> Color(0xFFDCEEE7)
        snapshot.persen >= 100 -> Color(0xFFFFDAD6)
        snapshot.persen >= 80 -> Color(0xFFFDE68A)
        else -> Color(0xFFB8F255)
    }
    val masukText = if (snapshot.hideBalance) "+Rp ••••••" else "+Rp ${nf.format(snapshot.masuk)}"
    val keluarText = if (snapshot.hideBalance) "-Rp ••••••" else "-Rp ${nf.format(snapshot.keluar)}"
    val mutedText = Color(0xFFDCEEE7)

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

    val cardBg = if (isLiquidGlass) R.drawable.bg_widget_liquid_glass else R.drawable.bg_widget_classic
    val badgeBg = R.drawable.bg_widget_glass_badge
    val primaryPillBg = R.drawable.bg_widget_lime_pill
    val secondaryPillBg = if (isLiquidGlass) R.drawable.bg_widget_glass_pill else R.drawable.bg_widget_pine_pill

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(cardBg))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Saldo Bulan Ini",
                style = TextStyle(
                    color = ColorProvider(mutedText),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openMainIntent)),
            )
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(badgeBg))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .clickable(actionStartActivity(openMainIntent)),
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
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(36.dp)
                    .background(ImageProvider(badgeBg))
                    .clickable(actionRunCallback<ToggleWidgetPrivacyAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(
                        if (snapshot.hideBalance) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_open,
                    ),
                    contentDescription = if (snapshot.hideBalance) "Tampilkan nominal" else "Sembunyikan nominal",
                    colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
                    modifier = GlanceModifier.size(17.dp),
                )
            }
        }

        // Matching Beranda PineHeroCard Rp prefix + bold tabular digits
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openMainIntent)),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = saldoPrefix,
                style = TextStyle(
                    color = ColorProvider(mutedText),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier.padding(bottom = 2.dp),
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = saldoDigits,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ColorProvider(Color(0x2BFFFFFF))),
        ) {}
        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openMainIntent)),
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Pemasukan",
                    style = TextStyle(color = ColorProvider(mutedText), fontSize = 10.sp),
                )
                Text(
                    text = masukText,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFB8F255)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Pengeluaran",
                    style = TextStyle(color = ColorProvider(mutedText), fontSize = 10.sp),
                )
                Text(
                    text = keluarText,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFFDAD6)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())
        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetGlassPill(
                label = "+ Catat",
                bgRes = primaryPillBg,
                fg = Color(0xFF0A382B),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(quickManualIntent)),
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            WidgetGlassPill(
                label = "Scan",
                bgRes = secondaryPillBg,
                fg = Color.White,
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(quickScanIntent)),
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            WidgetGlassPill(
                label = "Suara",
                bgRes = secondaryPillBg,
                fg = Color.White,
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(quickVoiceIntent)),
            )
        }
    }
}

@Composable
private fun WidgetGlassPill(
    label: String,
    bgRes: Int,
    fg: Color,
    modifier: GlanceModifier,
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .background(ImageProvider(bgRes))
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

class SakuKuWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(WIDGET_SIZE_1ROW, WIDGET_SIZE_2ROW))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadWidgetSnapshot(context)
        provideContent {
            SakuKuResponsiveWidget(
                context = context,
                snapshot = snapshot,
                isLiquidGlass = false,
            )
        }
    }
}
