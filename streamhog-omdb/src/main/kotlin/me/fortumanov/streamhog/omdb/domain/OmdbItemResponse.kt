package me.fortumanov.streamhog.omdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class OmdbItemResponse(
    @JsonProperty("Title")
    val title: String,

    @JsonProperty("Year")
    val year: String,

    @JsonProperty("Rated")
    val rated: String,

    @JsonProperty("Released")
    @JsonFormat(pattern = "dd MMM yyyy")
    val released: LocalDate,

    @JsonProperty("Season")
    val season: Int?,

    @JsonProperty("Episode")
    val episode: Int?,

    @JsonProperty("Runtime")
    val runtime: String,

    @JsonProperty("Genre")
    val genre: String,

    @JsonProperty("Director")
    val director: String,

    @JsonProperty("Writer")
    val writer: String,

    @JsonProperty("Actors")
    val actors: String,

    @JsonProperty("Plot")
    val plot: String,

    @JsonProperty("Language")
    val language: String,

    @JsonProperty("Country")
    val country: String,

    @JsonProperty("Awards")
    val awards: String,

    @JsonProperty("Poster")
    val poster: String,

    @JsonProperty("Ratings")
    val ratings: List<OmdbRating>,

    @JsonProperty("Metascore")
    val metaScore: String,

    val imdbRating: String,

    val imdbVotes: String,

    @JsonProperty("imdbID")
    val imdbId: String,

    @JsonProperty("seriesID")
    val seriesId: String?,

    @JsonProperty("Type")
    val type: String,

    @JsonProperty("DVD")
    val dvd: String?,

    @JsonProperty("BoxOffice")
    val boxOffice: String?,

    @JsonProperty("Production")
    val production: String?,

    @JsonProperty("Website")
    val website: String?,

    val totalSeasons: String?,

    @JsonProperty("Response")
    val response: String,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OmdbRating(
    @JsonProperty("Source")
    val source: String,

    @JsonProperty("Value")
    val value: String,
)
