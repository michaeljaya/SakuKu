package com.txttitle.sakuku.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object WidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var pendingJob: Job? = null

    suspend fun refreshNow(context: Context) {
        val appCtx = context.applicationContext
        runCatching { SakuKuMiniWidget().updateAll(appCtx) }
        runCatching { SakuKuGlassMiniWidget().updateAll(appCtx) }
    }

    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        pendingJob?.cancel()
        pendingJob = scope.launch {
            delay(120)
            refreshNow(appCtx)
        }
    }
}
