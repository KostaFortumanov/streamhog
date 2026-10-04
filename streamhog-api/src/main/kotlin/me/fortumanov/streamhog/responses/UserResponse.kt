package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.security.domain.UserRole
import java.time.LocalDateTime

data class UserResponse(
    val id: Long,
    val username: String,
    val role: UserRole,
    val dateCreated: LocalDateTime,
)
