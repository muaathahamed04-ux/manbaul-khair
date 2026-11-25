package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

object MadrasaNotificationHelper {
    private const val CHANNEL_ID = "madrasa_alerts"
    private const val PREFS_NAME = "madrasa_notified_prefs"
    private const val KEY_NOTIFIED_IDS = "notified_ids"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Madrasa Attendance & Notices",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant absence alerts and urgent notices from Manbaul Khairath Islamic College"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyOnce(
        context: Context,
        uniqueKey: String,
        title: String,
        message: String
    ) {
        if (!hasNotificationPermission(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_NOTIFIED_IDS, emptySet()) ?: emptySet()
        if (uniqueKey in seen) return

        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(uniqueKey.hashCode(), notification)
            prefs.edit().putStringSet(KEY_NOTIFIED_IDS, seen + uniqueKey).apply()
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
