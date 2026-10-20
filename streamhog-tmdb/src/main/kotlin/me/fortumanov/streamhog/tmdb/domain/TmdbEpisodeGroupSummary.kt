package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbEpisodeGroupSummary(
    val id: String,

    val name: String,

    val type: Int,

    @JsonProperty("group_count")
    val groupCount: Int,

    @JsonProperty("episode_count")
    val episodeCount: Int,
)
