package com.txttitle.sakuku.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.txttitle.sakuku.MainActivity
import com.txttitle.sakuku.R
import java.text.NumberFormat
import java.util.Locale

object NotificationHelper {
    const val CHANNEL_AUTO_RECORD = "sakuku_auto_record"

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

        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
        }
        val sign = if (tipe == "PEMASUKAN") "+Rp" else "-Rp"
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
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Tercatat otomatis: $sign ${nf.format(nominal)}")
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

        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
        }
        val sign = if (tipe == "PEMASUKAN") "+Rp" else "-Rp"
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
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Transaksi terdeteksi: $sign ${nf.format(nominal)}")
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
