package com.example.data.repository

import com.example.data.model.ChatConversation
import com.example.data.model.ChatMessage
import com.example.data.util.FirestoreErrorHandler
import com.example.data.util.OperationType
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firestore-backed repository for direct 1-on-1 conversations and real-time message history.
 */
class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val notificationRepository: NotificationRepository? = null
) {
    fun requireUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User is not authenticated")
    }

    val currentUserName: String
        get() = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم"

    val currentUserAvatarUrl: String
        get() = auth.currentUser?.photoUrl?.toString() ?: ""

    fun observeConversations(userId: String): Flow<List<ChatConversation>> = callbackFlow {
        val path = "conversations"
        val query = db.collection("conversations")
            .whereArrayContains("participantIds", userId)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                close(error)
                return@addSnapshotListener
            }

            val list = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                @Suppress("UNCHECKED_CAST")
                val participants = (data["participantIds"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                @Suppress("UNCHECKED_CAST")
                val names = (data["participantNames"] as? Map<*, *>)
                    ?.mapNotNull { (k, v) -> if (k != null && v != null) k.toString() to v.toString() else null }
                    ?.toMap() ?: emptyMap()
                @Suppress("UNCHECKED_CAST")
                val avatars = (data["participantAvatars"] as? Map<*, *>)
                    ?.mapNotNull { (k, v) -> if (k != null && v != null) k.toString() to v.toString() else null }
                    ?.toMap() ?: emptyMap()
                @Suppress("UNCHECKED_CAST")
                val unreadMap = (data["unreadCounts"] as? Map<*, *>)
                    ?.mapNotNull { (k, v) ->
                        val count = (v as? Number)?.toInt()
                        if (k != null && count != null) k.toString() to count else null
                    }?.toMap() ?: emptyMap()

                ChatConversation(
                    id = doc.id,
                    participantIds = participants,
                    participantNames = names,
                    participantAvatars = avatars,
                    lastMessage = data["lastMessage"] as? String ?: "",
                    lastSenderId = data["lastSenderId"] as? String ?: "",
                    lastMessageAt = (data["lastMessageAt"] as? Timestamp)?.toDate(),
                    unreadCounts = unreadMap,
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                    updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                )
            }?.sortedByDescending {
                (it.lastMessageAt ?: it.updatedAt ?: it.createdAt)?.time ?: 0L
            } ?: emptyList()

            trySend(list)
        }

        awaitClose { registration.remove() }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = callbackFlow {
        val path = "conversations/$conversationId/messages"
        val query = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                close(error)
                return@addSnapshotListener
            }

            val messages = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val participants = (data["participantIds"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                ChatMessage(
                    id = doc.id,
                    conversationId = data["conversationId"] as? String ?: conversationId,
                    senderId = data["senderId"] as? String ?: "",
                    senderName = data["senderName"] as? String ?: "",
                    senderAvatarUrl = data["senderAvatarUrl"] as? String ?: "",
                    recipientId = data["recipientId"] as? String ?: "",
                    participantIds = participants,
                    content = data["content"] as? String ?: "",
                    isRead = data["isRead"] as? Boolean ?: false,
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate()
                )
            } ?: emptyList()

            trySend(messages)
        }

        awaitClose { registration.remove() }
    }

    suspend fun getOrCreateConversation(
        otherUserId: String,
        otherUserName: String,
        otherUserAvatar: String
    ): String {
        val currentUid = requireUserId()
        require(otherUserId.isNotBlank() && otherUserId != currentUid) {
            "Invalid conversation participant"
        }

        val conversationId = ChatConversation.buildConversationId(currentUid, otherUserId)
        val path = "conversations/$conversationId"
        val convRef = db.collection("conversations").document(conversationId)

        try {
            val snapshot = convRef.get().await()
            val cleanOtherName = otherUserName.trim().ifBlank { "مستخدم" }
            val cleanMyName = currentUserName.trim().ifBlank { "مستخدم" }
            val participants = listOf(currentUid, otherUserId).sorted()

            if (!snapshot.exists()) {
                val payload = hashMapOf<String, Any>(
                    "id" to conversationId,
                    "participantIds" to participants,
                    "participantNames" to mapOf(
                        currentUid to cleanMyName,
                        otherUserId to cleanOtherName
                    ),
                    "participantAvatars" to mapOf(
                        currentUid to currentUserAvatarUrl,
                        otherUserId to otherUserAvatar
                    ),
                    "lastMessage" to "",
                    "lastSenderId" to "",
                    "unreadCounts" to mapOf(
                        currentUid to 0,
                        otherUserId to 0
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                convRef.set(payload).await()
            } else {
                convRef.update(
                    mapOf(
                        "participantNames.$currentUid" to cleanMyName,
                        "participantNames.$otherUserId" to cleanOtherName,
                        "participantAvatars.$currentUid" to currentUserAvatarUrl,
                        "participantAvatars.$otherUserId" to otherUserAvatar,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            return conversationId
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth)
            throw e
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        recipientId: String,
        recipientName: String,
        recipientAvatar: String,
        content: String
    ): String {
        val currentUid = requireUserId()
        val trimmedContent = content.trim()
        require(trimmedContent.isNotEmpty() && trimmedContent.length <= 2000) {
            "الرسالة يجب أن تكون بين 1 و 2000 حرف"
        }
        require(recipientId.isNotBlank() && recipientId != currentUid) {
            "المستلم غير صالح"
        }

        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        val path = "conversations/$conversationId/messages/${msgRef.id}"
        val participants = listOf(currentUid, recipientId).sorted()
        val cleanMyName = currentUserName.take(100).ifBlank { "مستخدم" }
        val cleanOtherName = recipientName.trim().take(100).ifBlank { "مستخدم" }

        try {
            val convSnapshot = convRef.get().await()
            val batch = db.batch()

            val msgPayload = hashMapOf<String, Any>(
                "id" to msgRef.id,
                "conversationId" to conversationId,
                "senderId" to currentUid,
                "senderName" to cleanMyName,
                "senderAvatarUrl" to currentUserAvatarUrl,
                "recipientId" to recipientId,
                "participantIds" to participants,
                "content" to trimmedContent,
                "isRead" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(msgRef, msgPayload)

            if (!convSnapshot.exists()) {
                val convPayload = hashMapOf<String, Any>(
                    "id" to conversationId,
                    "participantIds" to participants,
                    "participantNames" to mapOf(
                        currentUid to cleanMyName,
                        recipientId to cleanOtherName
                    ),
                    "participantAvatars" to mapOf(
                        currentUid to currentUserAvatarUrl,
                        recipientId to recipientAvatar
                    ),
                    "lastMessage" to trimmedContent.take(500),
                    "lastSenderId" to currentUid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to mapOf(
                        currentUid to 0,
                        recipientId to 1
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(convRef, convPayload)
            } else {
                batch.update(
                    convRef,
                    mapOf(
                        "participantNames.$currentUid" to cleanMyName,
                        "participantAvatars.$currentUid" to currentUserAvatarUrl,
                        "lastMessage" to trimmedContent.take(500),
                        "lastSenderId" to currentUid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "unreadCounts.$currentUid" to 0,
                        "unreadCounts.$recipientId" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()

            // Trigger in-app + FCM notification for recipient (non-fatal)
            try {
                notificationRepository?.sendNewMessageNotification(
                    recipientId = recipientId,
                    conversationId = conversationId,
                    messageContent = trimmedContent
                )
            } catch (_: Exception) {
                // Message persisted even if notification delivery failed
            }

            return msgRef.id
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
            throw e
        }
    }

    suspend fun markConversationAsRead(conversationId: String, messages: List<ChatMessage>) {
        val currentUid = requireUserId()
        val convRef = db.collection("conversations").document(conversationId)
        val path = "conversations/$conversationId"
        val unreadIncoming = messages.filter { !it.isRead && it.senderId != currentUid }

        try {
            val batch = db.batch()
            batch.update(
                convRef,
                mapOf(
                    "unreadCounts.$currentUid" to 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            unreadIncoming.forEach { msg ->
                val msgRef = convRef.collection("messages").document(msg.id)
                batch.update(msgRef, "isRead", true)
            }
            batch.commit().await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth)
        }
    }
}
