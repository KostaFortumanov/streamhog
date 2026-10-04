package me.fortumanov.streamhog.requests

data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
)
