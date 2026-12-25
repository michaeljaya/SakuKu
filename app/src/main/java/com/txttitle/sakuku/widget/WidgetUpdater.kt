package com.txttitle.sakuku.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetUpdater {
    suspend fun refreshNow(context: Context) {
        val appCtx = context.applicationContext
        runCatching { SakuKuWidget().updateAll(appCtx) }
        runCatching { SakuKuMiniWidget().updateAll(appCtx) }
        runCatching { SakuKuGlassWidget().updateAll(appCtx) }
        runCatching { SakuKuGlassMiniWidget().updateAll(appCtx) }
    }

    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            refreshNow(appCtx)
        }
    }
}
