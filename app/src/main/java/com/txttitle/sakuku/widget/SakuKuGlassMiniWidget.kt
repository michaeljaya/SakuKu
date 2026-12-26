package com.txttitle.sakuku.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent

class SakuKuGlassMiniWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(WIDGET_SIZE_1ROW, WIDGET_SIZE_2ROW))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetSnapshot(context)
        val snapshotFlow = observeWidgetSnapshot(context)
        provideContent {
            val snapshot by snapshotFlow.collectAsState(initial = initial)
            SakuKuResponsiveWidget(
                context = context,
                snapshot = snapshot,
                isLiquidGlass = true,
                forceCompact = false,
            )
        }
    }
}
