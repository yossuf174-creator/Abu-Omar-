package com.example.data.model

import java.util.Date

enum class UserSearchFilter(val label: String) {
    ALL("الكل"),
    NAME("بالاسم"),
    EMAIL("بالبريد")
}

data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val bio: String = "",
    val createdAt: Date? = null,
    val updatedAt: Date? = null,
    val isFriend: Boolean = false,
    val hasPendingSentRequest: Boolean = false,
    val hasPendingIncomingRequest: Boolean = false
) {
    /**
     * Checks if user matches search query by name or email.
     */
    fun matchesQuery(query: String, filter: UserSearchFilter = UserSearchFilter.ALL): Boolean {
        if (query.isBlank()) return true
        val cleanQuery = query.trim()
        return when (filter) {
            UserSearchFilter.ALL -> {
                displayName.contains(cleanQuery, ignoreCase = true) ||
                        email.contains(cleanQuery, ignoreCase = true)
            }
            UserSearchFilter.NAME -> {
                displayName.contains(cleanQuery, ignoreCase = true)
            }
            UserSearchFilter.EMAIL -> {
                email.contains(cleanQuery, ignoreCase = true)
            }
        }
    }
}
