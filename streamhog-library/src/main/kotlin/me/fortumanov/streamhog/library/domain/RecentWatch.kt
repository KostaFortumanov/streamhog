package me.fortumanov.streamhog.library.domain

import java.time.LocalDateTime

data class RecentWatch(
    val id: Long,
    val username: String,
    val media: VideoMediaItemInfoView,
    val positionMillis: Long,
    val watched: Boolean,
    val continueWatching: Boolean,
    val lastPlayed: LocalDateTime,
)
