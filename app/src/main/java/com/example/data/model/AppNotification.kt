package com.example.data.model

import java.util.Date

enum class NotificationType(val label: String) {
    FRIEND_REQUEST("طلب صداقة"),
    NEW_COMMENT("تعليق جديد"),
    NEW_MESSAGE("رسالة جديدة");

    companion object {
        fun fromString(value: String?): NotificationType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FRIEND_REQUEST
        }
    }
}

data class AppNotification(
    val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val type: NotificationType = NotificationType.FRIEND_REQUEST,
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val isRead: Boolean = false,
    val createdAt: Date? = null
)
