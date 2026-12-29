package me.fortumanov.streamhog.library.domain.api

import java.time.LocalDateTime

data class RecentWatchResponse(
    val id: Long,
    val username: String,
    val media: ActivityMediaResponse,
    val progressPercentage: Int,
    val watched: Boolean,
    val lastPlayed: LocalDateTime,
)
