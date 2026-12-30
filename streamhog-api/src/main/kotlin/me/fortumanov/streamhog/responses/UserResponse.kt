package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.security.domain.UserPermission
import me.fortumanov.streamhog.security.domain.UserRole
import java.time.LocalDateTime

data class UserResponse(
    val id: Long,
    val username: String,
    val role: UserRole,
    val permissions: Set<UserPermission>,
    val allLibraries: Boolean,
    val libraryIds: Set<Long>,
    val maxParentalAge: Int?,
    val allowUnrated: Boolean,
    val dateCreated: LocalDateTime,
)
