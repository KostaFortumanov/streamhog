package me.fortumanov.streamhog.library.domain.api

data class IdentifyCandidateResponse(
    val title: String,
    val originalTitle: String?,
    val year: Int?,
    val overview: String?,
    val posterUrl: String?,
    val tmdbId: String?,
    val imdbId: String?,
    val sources: List<String>,
)
