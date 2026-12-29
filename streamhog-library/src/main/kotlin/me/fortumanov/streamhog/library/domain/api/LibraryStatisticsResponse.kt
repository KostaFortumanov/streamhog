package me.fortumanov.streamhog.library.domain.api

data class LibraryStatisticsResponse(
    val movies: Long,
    val tvShows: Long,
    val seasons: Long,
    val episodes: Long,
    val people: Long,
    val durationMillis: Long,
)
