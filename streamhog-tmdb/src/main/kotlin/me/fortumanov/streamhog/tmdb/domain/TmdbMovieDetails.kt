package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbMovieDetails(
    override val id: Int,

    val title: String,

    val overview: String,

    val adult: Boolean,

    @JsonProperty("backdrop_path")
    val backdropPath: String?,

    @JsonProperty("belongs_to_collection")
    val belongsToCollection: TmdbCollection?,

    val budget: Int,

    val genres: List<TmdbNamedEntity>,

    val homepage: String?,

    @JsonProperty("imdb_id")
    override val imdbId: String,

    @JsonProperty("original_language")
    val originalLanguage: String,

    @JsonProperty("original_title")
    val originalTitle: String,

    val popularity: Double,

    @JsonProperty("poster_path")
    val posterPath: String?,

    @JsonProperty("production_companies")
    val productionCompanies: List<TmdbProductionCompany>,

    @JsonProperty("production_countries")
    val productionCountries: List<TmdbProductionCountry>,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("release_date")
    val releaseDate: LocalDate?,

    val revenue: Int,

    val runtime: Int,

    @JsonProperty("spoken_languages")
    val spokenLanguages: List<TmdbSpokenLanguage>,

    val status: String?,

    val tagline: String?,

    val video: Boolean,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("vote_count")
    val voteCount: Int,

    val keywords: TmdbKeywords,

    val credits: TmdbCredits,

    val images: TmdbImages,

    @JsonProperty("release_dates")
    val releaseDates: TmdbResultsListResponse<TmdbReleaseDates>,
) : TmdbIds

data class TmdbKeywords(val keywords: List<TmdbNamedEntity>)
