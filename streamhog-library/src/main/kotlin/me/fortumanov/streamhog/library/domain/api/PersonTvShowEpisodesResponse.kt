package me.fortumanov.streamhog.library.domain.api

data class PersonTvShowEpisodesResponse(
    val personId: Long,
    val personName: String,
    val tvShowId: Long,
    val tvShowTitle: String,
    val episodes: List<MediaCardItemResponse>,
)
