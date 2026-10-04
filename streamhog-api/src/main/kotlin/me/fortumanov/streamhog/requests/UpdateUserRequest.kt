package me.fortumanov.streamhog.requests

import me.fortumanov.streamhog.security.domain.UserRole

data class UpdateUserRequest(
    val role: UserRole,
    val password: String? = null,
)
