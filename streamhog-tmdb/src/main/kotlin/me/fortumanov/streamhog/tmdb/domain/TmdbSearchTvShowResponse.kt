package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

data class TmdbSearchTvShowResponse(
    val results: List<TmdbTvShow>,
)

data class TmdbTvShow(
    val adult: Boolean,
    @JsonProperty("backdrop_path")
    val backdropPath: String?,
    @JsonProperty("genre_ids")
    val genreIds: List<Int>,
    val id: Long,
    @JsonProperty("origin_country")
    val originCountry: List<String>,
    @JsonProperty("original_language")
    val originalLanguage: String,
    @JsonProperty("original_name")
    val originalName: String,
    val overview: String,
    val popularity: Double,
    @JsonProperty("poster_path")
    val posterPath: String?,
    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("first_air_date")
    val firstAirDate: LocalDate?,
    val name: String,
    @JsonProperty("vote_average")
    val voteAverage: Double,
    @JsonProperty("vote_count")
    val voteCount: Int,
)
