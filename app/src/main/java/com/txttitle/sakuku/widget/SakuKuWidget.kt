package com.txttitle.sakuku.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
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
import com.txttitle.sakuku.data.local.TransactionEntity
import com.txttitle.sakuku.data.local.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

internal val WIDGET_SIZE_1ROW = DpSize(220.dp, 50.dp)
internal val WIDGET_SIZE_2ROW = DpSize(220.dp, 164.dp)

internal data class WidgetSnapshot(
    val saldo: Long,
    val masuk: Long,
    val keluar: Long,
    val batas: Long,
    val persen: Int,
    val widgetHideBalance: Boolean,
)

internal fun computeWidgetSnapshot(
    allTx: List<TransactionEntity>,
    prefs: UserPrefs?,
): WidgetSnapshot {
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
        // Strictly independent from in-app hideBalance setting
        widgetHideBalance = prefs?.widgetHideBalance ?: false,
    )
}

internal suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
    val app = context.applicationContext as SakuKuApplication
    val allTx = runCatching { app.database.transactionDao().getAllVisible() }.getOrDefault(emptyList())
    val prefs = runCatching { app.repository.prefs.getCurrent() }.getOrNull()
    return computeWidgetSnapshot(allTx, prefs)
}

internal fun observeWidgetSnapshot(context: Context): Flow<WidgetSnapshot> {
    val app = context.applicationContext as SakuKuApplication
    return combine(
        app.database.transactionDao().observeAll(),
        app.repository.prefs.prefsFlow,
    ) { allTx, prefs ->
        computeWidgetSnapshot(allTx, prefs)
    }
}

@Composable
internal fun SakuKuResponsiveWidget(
    context: Context,
    snapshot: WidgetSnapshot,
    isLiquidGlass: Boolean,
    forceCompact: Boolean = false,
) {
    val size = LocalSize.current
    if (forceCompact || size.height < 164.dp) {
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
    val hidden = snapshot.widgetHideBalance
    val saldoPrefix = when {
        hidden -> "Rp"
        snapshot.saldo < 0 -> "-Rp"
        else -> "Rp"
    }
    val saldoDigits = when {
        hidden -> "••••••"
        snapshot.saldo < 0 -> nf.format(-snapshot.saldo)
        else -> nf.format(snapshot.saldo)
    }
    val mutedText = Color(0xFFD5EBE2)
    val limeColor = Color(0xFFB8F255)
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
    val eyeBg = if (hidden) R.drawable.bg_widget_eye_active else R.drawable.bg_widget_glass_badge
    val eyeTint = if (hidden) limeColor else Color.White

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(cardBg))
            .padding(start = 15.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(actionStartActivity(openMainIntent)),
        ) {
            Text(
                text = if (hidden) "SakuKu • Privasi" else "SakuKu",
                style = TextStyle(
                    color = ColorProvider(if (hidden) limeColor else mutedText),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = saldoPrefix,
                    style = TextStyle(
                        color = ColorProvider(mutedText),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = GlanceModifier.padding(bottom = 1.dp),
                )
                Spacer(modifier = GlanceModifier.width(3.dp))
                Text(
                    text = saldoDigits,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .background(ImageProvider(eyeBg))
                .clickable(actionRunCallback<ToggleWidgetPrivacyAction>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(
                    if (hidden) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_open,
                ),
                contentDescription = if (hidden) "Tampilkan nominal widget" else "Sembunyikan nominal widget",
                colorFilter = ColorFilter.tint(ColorProvider(eyeTint)),
                modifier = GlanceModifier.size(17.dp),
            )
        }
        Spacer(modifier = GlanceModifier.width(7.dp))
        Box(
            modifier = GlanceModifier
                .width(1.dp)
                .height(22.dp)
                .background(ColorProvider(Color(0x2EFFFFFF))),
        ) {}
        Spacer(modifier = GlanceModifier.width(7.dp))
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
                modifier = GlanceModifier.size(19.dp),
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
    val hidden = snapshot.widgetHideBalance
    val limeColor = Color(0xFFB8F255)
    val amberColor = Color(0xFFFDE68A)
    val coralColor = Color(0xFFFFDAD6)
    val mutedText = Color(0xFFD5EBE2)

    val saldoPrefix = when {
        hidden -> "Rp"
        snapshot.saldo < 0 -> "-Rp"
        else -> "Rp"
    }
    val saldoDigits = when {
        hidden -> "••••••••"
        snapshot.saldo < 0 -> nf.format(-snapshot.saldo)
        else -> nf.format(snapshot.saldo)
    }
    val badgeText = when {
        hidden -> "Privasi"
        snapshot.batas > 0L -> "${snapshot.persen}% batas"
        snapshot.masuk == 0L && snapshot.keluar > 0L -> "Pengeluaran"
        snapshot.masuk == 0L && snapshot.keluar == 0L -> "Bulan Ini"
        else -> "${snapshot.persen}% terpakai"
    }
    val progressColor = when {
        hidden -> limeColor
        snapshot.batas == 0L && snapshot.masuk == 0L && snapshot.keluar > 0L -> coralColor
        snapshot.persen >= 100 -> coralColor
        snapshot.persen >= 80 -> amberColor
        else -> limeColor
    }
    val badgeFg = when {
        hidden -> limeColor
        snapshot.batas == 0L && snapshot.masuk == 0L && snapshot.keluar == 0L -> mutedText
        else -> progressColor
    }
    val masukText = if (hidden) "+Rp ••••••" else "+Rp ${nf.format(snapshot.masuk)}"
    val keluarText = if (hidden) "-Rp ••••••" else "-Rp ${nf.format(snapshot.keluar)}"
    val progressFloat = if (hidden) 0f else (snapshot.persen / 100f).coerceIn(0f, 1f)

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
    val eyeBg = if (hidden) R.drawable.bg_widget_eye_active else R.drawable.bg_widget_glass_badge
    val eyeTint = if (hidden) limeColor else Color.White
    val primaryPillBg = R.drawable.bg_widget_lime_pill
    val secondaryPillBg = if (isLiquidGlass) R.drawable.bg_widget_glass_pill else R.drawable.bg_widget_pine_pill

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(cardBg))
            .padding(horizontal = 16.dp, vertical = 9.dp),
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
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openMainIntent)),
            )
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(badgeBg))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
                    .clickable(actionStartActivity(openMainIntent)),
            ) {
                Text(
                    text = badgeText,
                    style = TextStyle(
                        color = ColorProvider(badgeFg),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(30.dp)
                    .background(ImageProvider(eyeBg))
                    .clickable(actionRunCallback<ToggleWidgetPrivacyAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(
                        if (hidden) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_open,
                    ),
                    contentDescription = if (hidden) "Tampilkan nominal widget" else "Sembunyikan nominal widget",
                    colorFilter = ColorFilter.tint(ColorProvider(eyeTint)),
                    modifier = GlanceModifier.size(15.dp),
                )
            }
        }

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
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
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

        Spacer(modifier = GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = progressFloat,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(4.dp)
                .cornerRadius(4.dp),
            color = ColorProvider(progressColor),
            backgroundColor = ColorProvider(Color(0x28FFFFFF)),
        )
        Spacer(modifier = GlanceModifier.height(5.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openMainIntent)),
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Pemasukan",
                    style = TextStyle(
                        color = ColorProvider(mutedText),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(1.dp))
                Text(
                    text = masukText,
                    style = TextStyle(
                        color = ColorProvider(limeColor),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Pengeluaran",
                    style = TextStyle(
                        color = ColorProvider(mutedText),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(1.dp))
                Text(
                    text = keluarText,
                    style = TextStyle(
                        color = ColorProvider(coralColor),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())
        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetGlassPill(
                label = "Catat",
                iconRes = R.drawable.ic_widget_add,
                bgRes = primaryPillBg,
                fg = Color(0xFF0A382B),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(quickManualIntent)),
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            WidgetGlassPill(
                label = "Scan",
                iconRes = R.drawable.ic_widget_scan,
                bgRes = secondaryPillBg,
                fg = Color.White,
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(quickScanIntent)),
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            WidgetGlassPill(
                label = "Suara",
                iconRes = R.drawable.ic_widget_mic,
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
    iconRes: Int,
    bgRes: Int,
    fg: Color,
    modifier: GlanceModifier,
) {
    Box(
        modifier = modifier
            .height(35.dp)
            .background(ImageProvider(bgRes))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(fg)),
                modifier = GlanceModifier.size(14.dp),
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
                text = label,
                style = TextStyle(
                    color = ColorProvider(fg),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }
}
