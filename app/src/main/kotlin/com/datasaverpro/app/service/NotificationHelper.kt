package com.datasaverpro.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.datasaverpro.app.MainActivity
import com.datasaverpro.app.R
import com.datasaverpro.app.stats.StatsSnapshot
import com.datasaverpro.app.utils.Format

/** Builds the ongoing foreground-service notification and its channel. */
object NotificationHelper {
    const val CHANNEL_ID = "data_saver_pro_tunnel"
    const val QUOTA_CHANNEL_ID = "data_saver_pro_limits"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val mgr = context.getSystemService(NotificationManager::class.java)
        if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.vpn_channel_name),
                NotificationManager.IMPORTANCE_LOW, // silent, no sound/vibration
            ).apply {
                description = context.getString(R.string.vpn_channel_desc)
                setShowBadge(false)
            }
            mgr.createNotificationChannel(channel)
        }
    }

    fun ensureQuotaChannel(context: Context) {
        val mgr = context.getSystemService(NotificationManager::class.java)
        if (mgr.getNotificationChannel(QUOTA_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                QUOTA_CHANNEL_ID,
                context.getString(R.string.quota_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.quota_channel_desc)
                setShowBadge(true)
            }
            mgr.createNotificationChannel(channel)
        }
    }

    /** Stable per-package id so a newer alert replaces the older one. */
    fun quotaNotificationId(packageName: String): Int =
        2000 + (packageName.hashCode() and 0x7FFF_FFFF) % 1000

    fun buildQuotaAlert(context: Context, title: String, text: String): Notification {
        val contentIntent = PendingIntent.getActivity(
            context, 3,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(context, QUOTA_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    fun build(context: Context, status: VpnStatus, snapshot: StatsSnapshot): Notification {
        val contentIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            context, 1,
            Intent(context, DataSaverVpnService::class.java).setAction(VpnActions.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val pauseResume = if (status.state == TunnelState.PAUSED) {
            VpnActions.ACTION_RESUME to context.getString(R.string.action_resume_all)
        } else {
            VpnActions.ACTION_PAUSE to context.getString(R.string.action_pause_all)
        }
        val pauseIntent = PendingIntent.getService(
            context, 2,
            Intent(context, DataSaverVpnService::class.java).setAction(pauseResume.first),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val text = context.getString(
            R.string.vpn_notification_text,
            status.controlledAppCount,
            Format.rate(snapshot.liveDownloadBps),
            Format.rate(snapshot.liveUploadBps),
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(context.getString(R.string.vpn_notification_title))
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, context.getString(R.string.action_stop), stopIntent)
            .addAction(0, pauseResume.second, pauseIntent)
            .build()
    }
}
