package com.example.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Date

@IgnoreExtraProperties
data class Post(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String = "",
    val content: String = "",
    val imageUri: String = "",
    val hashtags: List<String> = emptyList(),
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val createdAt: Date? = null,
    val updatedAt: Date? = null,
    val isLikedByCurrentUser: Boolean = false
) {
    /**
     * Alias for likes counter property.
     */
    val likes: Int get() = likesCount

    /**
     * Convenient alias for current user liked state.
     */
    val isLiked: Boolean get() = isLikedByCurrentUser
}
