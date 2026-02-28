package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbMovie(
    val id: Int,

    val title: String,

    val overview: String,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("release_date")
    val releaseDate: LocalDate?,

    @JsonProperty("original_title")
    val originalTitle: String?,

    val adult: Boolean,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("vote_count")
    val voteCount: Int,

    @JsonProperty("genre_ids")
    val genreIds: List<Int>,

    @JsonProperty("original_language")
    val originalLanguage: String?,

    val popularity: Double,

    @JsonProperty("backdrop_path")
    val backdropPath: String?,

    @JsonProperty("poster_path")
    val posterPath: String?,

    val video: Boolean,
)
