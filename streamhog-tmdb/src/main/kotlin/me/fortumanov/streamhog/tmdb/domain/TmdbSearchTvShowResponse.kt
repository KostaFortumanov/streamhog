package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbTvShow(
    val id: Int,

    val name: String,

    val overview: String,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("first_air_date")
    val firstAirDate: LocalDate?,

    @JsonProperty("original_name")
    val originalName: String?,

    val adult: Boolean,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("vote_count")
    val voteCount: Int,

    @JsonProperty("genre_ids")
    val genreIds: List<Int>,

    @JsonProperty("origin_country")
    val originCountry: List<String>,

    @JsonProperty("original_language")
    val originalLanguage: String?,

    val popularity: Double,

    @JsonProperty("backdrop_path")
    val backdropPath: String?,

    @JsonProperty("poster_path")
    val posterPath: String?,
)
