package com.example.notifications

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
import com.example.MainActivity
import com.example.R
import com.example.data.model.NotificationType

/**
 * Manages Android notification channels, runtime permission checks,
 * and system notification rendering for FCM push messages and real-time events.
 */
object NotificationHelper {

    const val CHANNEL_FRIEND_REQUESTS = "social_friend_requests"
    const val CHANNEL_COMMENTS = "social_post_comments"
    const val CHANNEL_MESSAGES = "social_chat_messages"
    const val CHANNEL_GENERAL = "social_general"

    const val EXTRA_NOTIFICATION_TYPE = "extra_notification_type"
    const val EXTRA_TARGET_ID = "extra_target_id"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val friendChannel = NotificationChannel(
                CHANNEL_FRIEND_REQUESTS,
                context.getString(R.string.channel_friend_requests_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_friend_requests_desc)
                enableVibration(true)
            }

            val commentsChannel = NotificationChannel(
                CHANNEL_COMMENTS,
                context.getString(R.string.channel_comments_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_comments_desc)
                enableVibration(true)
            }

            val messagesChannel = NotificationChannel(
                CHANNEL_MESSAGES,
                context.getString(R.string.channel_messages_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_messages_desc)
                enableVibration(true)
            }

            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                context.getString(R.string.channel_general_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_general_desc)
            }

            manager.createNotificationChannels(
                listOf(friendChannel, commentsChannel, messagesChannel, generalChannel)
            )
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

    fun showNotification(
        context: Context,
        notificationId: String,
        type: NotificationType,
        title: String,
        body: String,
        targetId: String = ""
    ) {
        createNotificationChannels(context)

        if (!hasNotificationPermission(context)) {
            return
        }

        val channelId = when (type) {
            NotificationType.FRIEND_REQUEST -> CHANNEL_FRIEND_REQUESTS
            NotificationType.NEW_COMMENT -> CHANNEL_COMMENTS
            NotificationType.NEW_MESSAGE -> CHANNEL_MESSAGES
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_TYPE, type.name)
            putExtra(EXTRA_TARGET_ID, targetId)
        }

        val requestCode = notificationId.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(requestCode, builder.build())
        } catch (_: SecurityException) {
            // Permission may have been revoked concurrently
        }
    }
}
