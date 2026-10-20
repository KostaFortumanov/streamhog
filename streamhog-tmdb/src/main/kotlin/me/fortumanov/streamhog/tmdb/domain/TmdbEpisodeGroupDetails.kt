package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbEpisodeGroupDetails(
    val id: String,

    val name: String,

    val type: Int,

    val groups: List<TmdbEpisodeGroup>,
)
