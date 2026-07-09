package me.fortumanov.streamhog.library.domain.api

data class SeasonResponse(
    val id: Long,
    val label: String,
    val number: Int,
    val overview: String?,
    val imageUrl: String?,
    val unwatchedEpisodeCount: Int,
)
