package me.fortumanov.streamhog.omdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

data class OmdbSeasonResponse(
    @JsonProperty("Title")
    val title: String,

    @JsonProperty("Season")
    val season: Int,

    val totalSeasons: Int,

    @JsonProperty("Episodes")
    val episodes: List<OmdbSeasonEpisode>,
)

data class OmdbSeasonEpisode(
    @JsonProperty("Title")
    val title: String,

    @JsonProperty("Released")
    @JsonFormat(pattern = "yyyy-MM-dd")
    val released: LocalDate,

    @JsonProperty("Episode")
    val episode: Int,

    val imdbRating: String,

    @JsonProperty("imdbID")
    val imdbId: String,
)
