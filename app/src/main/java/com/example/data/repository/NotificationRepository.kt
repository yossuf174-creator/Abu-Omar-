package com.example.data.repository

import android.util.Log
import com.example.data.model.AppNotification
import com.example.data.model.NotificationType
import com.example.data.util.FirestoreErrorHandler
import com.example.data.util.OperationType
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Manages FCM registration tokens, topic subscriptions, and Firestore-backed
 * notification delivery for friend requests, post comments, and direct messages.
 */
class NotificationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    fun requireUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User is not authenticated")
    }

    val currentUserName: String
        get() = auth.currentUser?.displayName ?: "مستخدم"

    val currentUserAvatarUrl: String
        get() = auth.currentUser?.photoUrl?.toString() ?: ""

    suspend fun syncFcmToken() {
        val uid = auth.currentUser?.uid ?: return
        try {
            val messaging = FirebaseMessaging.getInstance()
            val token = messaging.token.await()
            if (token.isNotBlank()) {
                saveFcmToken(token)
            }
            messaging.subscribeToTopic("user_$uid").await()
        } catch (e: Exception) {
            Log.w(TAG, "FCM token sync skipped or failed: ${e.message}")
        }
    }

    suspend fun saveFcmToken(token: String) {
        val uid = auth.currentUser?.uid ?: return
        if (token.isBlank()) return
        val path = "users/$uid"
        try {
            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "fcmToken" to token,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snapshot.exists()) {
                payload["displayName"] = currentUserName.ifBlank { "مستخدم" }
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            userRef.set(payload, SetOptions.merge()).await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth)
            throw e
        }
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = callbackFlow {
        val path = "users/$userId/notifications"
        val query = db.collection("users").document(userId)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                close(error)
                return@addSnapshotListener
            }

            val notifications = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                AppNotification(
                    id = doc.id,
                    recipientId = data["recipientId"] as? String ?: userId,
                    senderId = data["senderId"] as? String ?: "",
                    senderName = data["senderName"] as? String ?: "",
                    senderAvatarUrl = data["senderAvatarUrl"] as? String ?: "",
                    type = NotificationType.fromString(data["type"] as? String),
                    title = data["title"] as? String ?: "",
                    body = data["body"] as? String ?: "",
                    targetId = data["targetId"] as? String ?: "",
                    isRead = data["isRead"] as? Boolean ?: false,
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate()
                )
            } ?: emptyList()

            trySend(notifications)
        }

        awaitClose { registration.remove() }
    }

    suspend fun sendFriendRequestNotification(
        recipientId: String,
        requestId: String
    ): String? {
        val senderUid = requireUserId()
        if (recipientId.isBlank() || recipientId == senderUid) return null

        val notifRef = db.collection("users").document(recipientId)
            .collection("notifications").document()
        val path = "users/$recipientId/notifications/${notifRef.id}"

        val sender = currentUserName.ifBlank { "مستخدم" }
        val payload = buildNotificationPayload(
            notificationId = notifRef.id,
            recipientId = recipientId,
            senderId = senderUid,
            senderName = sender,
            senderAvatarUrl = currentUserAvatarUrl,
            type = NotificationType.FRIEND_REQUEST,
            title = "طلب صداقة جديد",
            body = "أرسل لك $sender طلب صداقة جديد",
            targetId = requestId
        )

        try {
            notifRef.set(payload).await()
            return notifRef.id
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
            throw e
        }
    }

    suspend fun sendCommentNotification(
        postAuthorId: String,
        postId: String,
        commentContent: String
    ): String? {
        val senderUid = requireUserId()
        if (postAuthorId.isBlank() || postAuthorId == senderUid) return null

        val notifRef = db.collection("users").document(postAuthorId)
            .collection("notifications").document()
        val path = "users/$postAuthorId/notifications/${notifRef.id}"

        val sender = currentUserName.ifBlank { "مستخدم" }
        val snippet = commentContent.trim().let {
            if (it.length > 80) "${it.take(80)}…" else it
        }
        val payload = buildNotificationPayload(
            notificationId = notifRef.id,
            recipientId = postAuthorId,
            senderId = senderUid,
            senderName = sender,
            senderAvatarUrl = currentUserAvatarUrl,
            type = NotificationType.NEW_COMMENT,
            title = "تعليق جديد على منشورك",
            body = "علّق $sender: $snippet",
            targetId = postId
        )

        try {
            notifRef.set(payload).await()
            return notifRef.id
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
            throw e
        }
    }

    suspend fun sendNewMessageNotification(
        recipientId: String,
        conversationId: String,
        messageContent: String
    ): String? {
        val senderUid = requireUserId()
        if (recipientId.isBlank() || recipientId == senderUid) return null

        val notifRef = db.collection("users").document(recipientId)
            .collection("notifications").document()
        val path = "users/$recipientId/notifications/${notifRef.id}"

        val sender = currentUserName.ifBlank { "مستخدم" }
        val snippet = messageContent.trim().let {
            if (it.length > 90) "${it.take(90)}…" else it
        }
        val payload = buildNotificationPayload(
            notificationId = notifRef.id,
            recipientId = recipientId,
            senderId = senderUid,
            senderName = sender,
            senderAvatarUrl = currentUserAvatarUrl,
            type = NotificationType.NEW_MESSAGE,
            title = "رسالة جديدة من $sender",
            body = snippet,
            targetId = conversationId
        )

        try {
            notifRef.set(payload).await()
            return notifRef.id
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
            throw e
        }
    }

    suspend fun markAsRead(notificationId: String) {
        val uid = requireUserId()
        val path = "users/$uid/notifications/$notificationId"
        try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update("isRead", true)
                .await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth)
            throw e
        }
    }

    suspend fun markAllAsRead(unreadNotificationIds: List<String>) {
        val uid = requireUserId()
        if (unreadNotificationIds.isEmpty()) return
        val path = "users/$uid/notifications"
        try {
            val batch = db.batch()
            val notifCollection = db.collection("users").document(uid).collection("notifications")
            unreadNotificationIds.forEach { id ->
                batch.update(notifCollection.document(id), "isRead", true)
            }
            batch.commit().await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth)
            throw e
        }
    }

    suspend fun deleteNotification(notificationId: String) {
        val uid = requireUserId()
        val path = "users/$uid/notifications/$notificationId"
        try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .delete()
                .await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path, auth)
            throw e
        }
    }

    companion object {
        private const val TAG = "NotificationRepository"

        fun buildNotificationPayload(
            notificationId: String,
            recipientId: String,
            senderId: String,
            senderName: String,
            senderAvatarUrl: String,
            type: NotificationType,
            title: String,
            body: String,
            targetId: String
        ): HashMap<String, Any> {
            return hashMapOf(
                "id" to notificationId,
                "recipientId" to recipientId,
                "senderId" to senderId,
                "senderName" to senderName.take(100).ifBlank { "مستخدم" },
                "senderAvatarUrl" to senderAvatarUrl,
                "type" to type.name,
                "title" to title.take(150),
                "body" to body.take(500),
                "targetId" to targetId,
                "isRead" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        }
    }
}
