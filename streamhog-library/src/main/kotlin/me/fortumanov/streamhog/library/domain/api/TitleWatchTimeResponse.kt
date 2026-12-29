package me.fortumanov.streamhog.library.domain.api

data class TitleWatchTimeResponse(
    val id: String,
    val title: String,
    val mediaItemId: Long?,
    val tvShowId: Long?,
    val watchedMillis: Long,
)
