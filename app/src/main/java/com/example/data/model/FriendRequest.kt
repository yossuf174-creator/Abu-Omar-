package com.example.data.model

import java.util.Date

enum class FriendRequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED
}

data class FriendRequest(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val receiverAvatarUrl: String = "",
    val status: FriendRequestStatus = FriendRequestStatus.PENDING,
    val createdAt: Date? = null,
    val updatedAt: Date? = null
)
