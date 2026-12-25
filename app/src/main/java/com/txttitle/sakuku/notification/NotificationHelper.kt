package com.txttitle.sakuku.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.txttitle.sakuku.MainActivity
import com.txttitle.sakuku.R
import com.txttitle.sakuku.ui.components.FormatUtils

object NotificationHelper {
    const val CHANNEL_AUTO_RECORD = "sakuku_auto_record"
    private const val ACCENT_PINE = 0xFF0E4D3B.toInt()

    fun ensureChannels(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_AUTO_RECORD,
            "Deteksi Transaksi Otomatis",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Notifikasi saat SakuKu mencatat transaksi dari m-banking atau e-money."
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun appLargeIcon(context: Context) =
        runCatching { BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher) }.getOrNull()

    fun showAutoRecorded(
        context: Context,
        txId: String,
        judul: String,
        nominal: Long,
        tipe: String,
        kantong: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val amount = FormatUtils.formatSignedRp(nominal, tipe)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_TX_ID", txId)
        }
        val pi = PendingIntent.getActivity(
            context,
            txId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_AUTO_RECORD)
            .setSmallIcon(R.drawable.ic_notif_sakuku)
            .setLargeIcon(appLargeIcon(context))
            .setColor(ACCENT_PINE)
            .setContentTitle("Tercatat otomatis: $amount")
            .setContentText("$judul • $kantong")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(txId.hashCode(), notification)
        }
    }

    fun showDetectedReminder(
        context: Context,
        hash: String,
        judul: String,
        nominal: Long,
        tipe: String,
        kantong: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val amount = FormatUtils.formatSignedRp(nominal, tipe)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_ROUTE", "catat")
        }
        val pi = PendingIntent.getActivity(
            context,
            hash.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_AUTO_RECORD)
            .setSmallIcon(R.drawable.ic_notif_sakuku)
            .setLargeIcon(appLargeIcon(context))
            .setColor(ACCENT_PINE)
            .setContentTitle("Transaksi terdeteksi: $amount")
            .setContentText("Ketuk untuk mencatat $judul ($kantong)")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(hash.hashCode(), notification)
        }
    }
}
