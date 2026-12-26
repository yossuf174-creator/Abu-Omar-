package com.example.data.model

import java.util.Date

data class Friend(
    val friendId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val email: String = "",
    val since: Date? = null
)
