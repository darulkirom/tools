package com.tools.app.updater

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
import com.tools.app.MainActivity
import com.tools.app.R

object UpdateNotifications {
    const val CHANNEL_ID = "app_updates"
    private const val NOTIFICATION_ID = 4102

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Pembaruan aplikasi", NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = "Pemberitahuan saat versi baru Tools tersedia" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    fun showAvailable(context: Context, version: String, releaseUrl: String): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_updates", true)
            putExtra("install_downloaded_update", true)
            putExtra("release_url", releaseUrl)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, NOTIFICATION_ID, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Pembaruan Tools siap dipasang")
            .setContentText("Versi $version sudah diunduh. Ketuk untuk memasang.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Tools versi $version sudah diunduh dan diverifikasi. Ketuk untuk membuka pemasang Android.",
                ),
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            return true
        } catch (_: SecurityException) {
            return false
        }
    }
}
