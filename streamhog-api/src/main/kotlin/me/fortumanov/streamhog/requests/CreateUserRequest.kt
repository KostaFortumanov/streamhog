package me.fortumanov.streamhog.requests

import me.fortumanov.streamhog.security.domain.UserRole

data class CreateUserRequest(
    val username: String,
    val password: String,
    val role: UserRole,
)
