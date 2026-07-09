package me.fortumanov.streamhog.library.domain.api

data class SeasonDetailsResponse(
    val id: Long,
    val number: Int,
    val label: String,
    val overview: String?,
    val year: String?,
    val episodeCount: Int,
    val tvShowId: Long,
    val tvShowTitle: String,
    val episodes: List<MediaCardItemResponse>,
)
