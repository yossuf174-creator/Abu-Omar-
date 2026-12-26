package com.example.data.model

import java.util.Date

data class ChatConversation(
    val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantAvatars: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val lastMessageAt: Date? = null,
    val unreadCounts: Map<String, Int> = emptyMap(),
    val createdAt: Date? = null,
    val updatedAt: Date? = null
) {
    fun otherParticipantId(currentUserId: String): String {
        return participantIds.firstOrNull { it != currentUserId } ?: currentUserId
    }

    fun otherParticipantName(currentUserId: String): String {
        val otherId = otherParticipantId(currentUserId)
        return participantNames[otherId]?.takeIf { it.isNotBlank() } ?: "مستخدم"
    }

    fun otherParticipantAvatar(currentUserId: String): String {
        val otherId = otherParticipantId(currentUserId)
        return participantAvatars[otherId] ?: ""
    }

    fun unreadCountFor(userId: String): Int {
        return (unreadCounts[userId] ?: 0).coerceAtLeast(0)
    }

    companion object {
        fun buildConversationId(uidA: String, uidB: String): String {
            val cleanA = uidA.trim()
            val cleanB = uidB.trim()
            return if (cleanA <= cleanB) "${cleanA}_${cleanB}" else "${cleanB}_${cleanA}"
        }
    }
}

data class ChatMessage(
    val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val recipientId: String = "",
    val participantIds: List<String> = emptyList(),
    val content: String = "",
    val isRead: Boolean = false,
    val createdAt: Date? = null
)
