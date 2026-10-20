package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbEpisodeGroupEpisode(
    val order: Int,

    @JsonProperty("season_number")
    val seasonNumber: Int,

    @JsonProperty("episode_number")
    val episodeNumber: Int,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("air_date")
    val airDate: LocalDate?,
)
