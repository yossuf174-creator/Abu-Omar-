package com.example.notifications

import android.util.Log
import com.example.R
import com.example.data.model.NotificationType
import com.example.data.repository.NotificationRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service handling incoming push notifications
 * for new friend requests, post comments, and direct chat messages.
 */
class AppFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token refreshed")

        val auth = Firebase.auth
        if (auth.currentUser != null) {
            serviceScope.launch {
                try {
                    val databaseId = applicationContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    val repository = NotificationRepository(db, auth)
                    repository.saveFcmToken(token)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to persist refreshed FCM token", e)
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM message received from: ${remoteMessage.from}")

        val data = remoteMessage.data
        val type = NotificationType.fromString(data["type"])

        val defaultTitle = when (type) {
            NotificationType.FRIEND_REQUEST -> getString(R.string.new_friend_request_notif_title)
            NotificationType.NEW_COMMENT -> getString(R.string.new_comment_notif_title)
            NotificationType.NEW_MESSAGE -> getString(R.string.new_message_notif_title)
        }

        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title
            ?: defaultTitle

        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body
            ?: ""

        if (body.isNotBlank()) {
            val targetId = data["targetId"]
                ?: data["conversationId"]
                ?: data["postId"]
                ?: data["requestId"]
                ?: ""
            val notifId = data["notificationId"]
                ?: remoteMessage.messageId
                ?: System.currentTimeMillis().toString()

            NotificationHelper.showNotification(
                context = applicationContext,
                notificationId = notifId,
                type = type,
                title = title,
                body = body,
                targetId = targetId
            )
        }
    }

    companion object {
        private const val TAG = "AppFcmService"
    }
}
