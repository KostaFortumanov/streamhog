package me.fortumanov.streamhog.library.domain.api

data class UserWatchTimeResponse(
    val userId: Long,
    val username: String,
    val watchedMillis: Long,
)
