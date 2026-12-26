package com.txttitle.sakuku.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.txttitle.sakuku.SakuKuApplication

class ToggleWidgetPrivacyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appCtx = context.applicationContext
        val app = appCtx as SakuKuApplication
        val current = runCatching { app.repository.prefs.getCurrent() }.getOrNull()
        val nextHide = !(current?.widgetHideBalance ?: false)
        app.repository.prefs.setWidgetHideBalance(nextHide)
        WidgetUpdater.refreshNow(appCtx)
    }
}
