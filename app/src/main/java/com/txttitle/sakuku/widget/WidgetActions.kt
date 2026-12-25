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
        val app = context.applicationContext as SakuKuApplication
        val current = runCatching { app.repository.prefs.getCurrent() }.getOrNull()
        val nextHide = !(current?.hideBalance ?: false)
        app.repository.prefs.setHideBalance(nextHide)
        WidgetUpdater.refreshNow(context.applicationContext)
    }
}
