package me.fortumanov.streamhog.responses

import java.time.LocalDateTime

data class SessionResponse(
    val id: Long,
    val username: String,
    val deviceName: String,
    val dateCreated: LocalDateTime,
    val lastUsed: LocalDateTime?,
    val current: Boolean,
)
