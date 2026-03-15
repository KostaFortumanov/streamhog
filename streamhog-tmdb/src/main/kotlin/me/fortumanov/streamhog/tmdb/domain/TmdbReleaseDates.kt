package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbReleaseDates(
    @JsonProperty("iso_3166_1")
    val iso31661: String,

    @JsonProperty("release_dates")
    val releaseDates: List<TmdbReleaseDate>,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbReleaseDate(
    val certification: String,

    @JsonProperty("iso_639_1")
    val iso6391: String,

    val note: String,

    @JsonProperty("release_date")
    val releaseDate: String,

    val type: Int,
)
