package me.fortumanov.streamhog.library.event

data class MediaWatchedEvent(
    val userId: Long,
    val mediaItemId: Long,
    val watchedMillis: Long,
)
