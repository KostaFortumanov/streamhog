package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.security.domain.UserPermission
import me.fortumanov.streamhog.security.domain.UserRole

data class AuthenticationResponse(
    val id: Long,
    val username: String,
    val role: UserRole,
    val permissions: Set<UserPermission>,
)
