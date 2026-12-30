package me.fortumanov.streamhog.requests

import me.fortumanov.streamhog.security.domain.UserPermission
import me.fortumanov.streamhog.security.domain.UserRole

data class UpdateUserRequest(
    val role: UserRole,
    val permissions: Set<UserPermission>,
    val allLibraries: Boolean,
    val libraryIds: Set<Long>,
    val allowUnrated: Boolean,
    val maxParentalAge: Int? = null,
    val password: String? = null,
)
