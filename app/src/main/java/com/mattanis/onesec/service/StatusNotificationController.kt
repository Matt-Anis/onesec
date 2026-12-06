package com.mattanis.onesec.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mattanis.onesec.MainActivity
import com.mattanis.onesec.R

class StatusNotificationController(
    private val context: Context,
) {
    private var channelCreated = false

    fun ensureChannel() {
        if (channelCreated) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Live usage status",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Persistent status showing today's phone screen time and remaining limit for the open app."
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
        channelCreated = true
    }

    fun buildMinimalServiceNotification(guardingEnabled: Boolean): Notification =
        buildNotification(
            StatusNotificationContent(
                title = "onesec",
                text = if (guardingEnabled) "Guard active" else "Guard paused",
                chronometerMode = ChronometerMode.NONE,
            ),
        )

    fun buildNotification(content: StatusNotificationContent): Notification {
        ensureChannel()

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(ACTION_NOTIFICATION_DISMISSED).apply {
            setPackage(context.packageName)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_DISMISSED,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_onesec)
            .setColor(ACCENT_COLOR_INT)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(deletePendingIntent)

        when (content.chronometerMode) {
            ChronometerMode.COUNT_UP -> {
                builder
                    .setShowWhen(true)
                    .setWhen(content.chronometerBaseEpochMs)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(false)
            }

            ChronometerMode.COUNT_DOWN -> {
                builder
                    .setShowWhen(true)
                    .setWhen(content.chronometerBaseEpochMs)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
            }

            ChronometerMode.NONE -> {
                builder
                    .setShowWhen(false)
                    .setUsesChronometer(false)
                    .setChronometerCountDown(false)
            }
        }

        if (content.progressMax > 0) {
            builder.setProgress(content.progressMax, content.progressCurrent, false)
        } else {
            builder.setProgress(0, 0, false)
        }

        return builder.build()
    }

    @SuppressLint("MissingPermission")
    fun update(content: StatusNotificationContent) {
        if (!PermissionStatusProvider.isNotificationsGranted(context)) return
        val notification = buildNotification(content)
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun updateNotification(notification: Notification) {
        if (!PermissionStatusProvider.isNotificationsGranted(context)) return
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancel() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    companion object {
        const val CHANNEL_ID: String = "onesec_live_status"
        const val NOTIFICATION_ID: Int = 1001
        const val ACTION_NOTIFICATION_DISMISSED: String =
            "com.mattanis.onesec.action.STATUS_NOTIFICATION_DISMISSED"

        private const val ACCENT_COLOR_INT: Int = 0xFFC8B898.toInt()
        private const val REQUEST_OPEN_APP: Int = 101
        private const val REQUEST_DISMISSED: Int = 102
    }
}
