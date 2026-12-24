package com.txttitle.sakuku.notification

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.txttitle.sakuku.SakuKuApplication
import com.txttitle.sakuku.data.local.TxSource
import com.txttitle.sakuku.data.parser.NotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PaymentNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (posted.packageName == packageName) return

        val extras = posted.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val body = bigText.ifBlank { text }

        val app = applicationContext as? SakuKuApplication ?: return
        val repo = app.repository

        serviceScope.launch {
            val prefs = repo.prefs.getCurrent()
            if (!prefs.notifReaderEnabled) return@launch

            val parsed = NotificationParser.parse(
                packageName = posted.packageName,
                title = title,
                body = body,
                postTimeMs = posted.postTime,
                allowedPackages = prefs.allowedNotifApps,
            ) ?: return@launch

            if (repo.existsNotificationHash(parsed.hash)) return@launch

            if (prefs.notifAutoSave) {
                val txId = repo.saveTransaction(
                    judul = parsed.judul,
                    nominal = parsed.nominal,
                    tipe = parsed.tipe,
                    kategori = parsed.kategori,
                    kantong = parsed.kantong,
                    tanggalEpochMs = posted.postTime,
                    catatan = parsed.catatan,
                    isPrioritas = parsed.tipe == "PENGELUARAN" && (parsed.kategori == "Tagihan" || parsed.kategori == "Kesehatan"),
                    source = TxSource.NOTIFICATION,
                    notificationHash = parsed.hash,
                )
                NotificationHelper.showAutoRecorded(
                    context = applicationContext,
                    txId = txId,
                    judul = parsed.judul,
                    nominal = parsed.nominal,
                    tipe = parsed.tipe,
                    kantong = parsed.kantong,
                )
            } else {
                NotificationHelper.showDetectedReminder(
                    context = applicationContext,
                    hash = parsed.hash,
                    judul = parsed.judul,
                    nominal = parsed.nominal,
                    tipe = parsed.tipe,
                    kantong = parsed.kantong,
                )
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isNotificationAccessGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            val target = ComponentName(context, PaymentNotificationListenerService::class.java).flattenToString()
            return flat.split(':').any { it.equals(target, ignoreCase = true) || it.contains(context.packageName) }
        }
    }
}
