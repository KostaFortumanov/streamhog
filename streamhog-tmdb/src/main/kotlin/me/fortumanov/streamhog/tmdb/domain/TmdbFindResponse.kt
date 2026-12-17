package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbFindResponse(
    @JsonProperty("movie_results")
    val movieResults: List<TmdbMovie> = emptyList(),

    @JsonProperty("tv_results")
    val tvResults: List<TmdbTvShow> = emptyList(),
)
