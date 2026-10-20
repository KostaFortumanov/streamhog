package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbEpisodeGroup(
    val id: String,

    val name: String,

    val order: Int,

    val episodes: List<TmdbEpisodeGroupEpisode>,
)
