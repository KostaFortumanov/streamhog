package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbTvShowDetails(
    override val id: Int,

    val name: String,

    val overview: String,

    val adult: Boolean,

    @JsonProperty("backdrop_path")
    val backdropPath: String?,

    @JsonProperty("created_by")
    val createdBy: List<TmdbPerson>,

    @JsonProperty("episode_run_time")
    val episodeRunTime: List<Int>,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("first_air_date")
    val firstAirDate: LocalDate?,

    val genres: List<TmdbNamedEntity>,

    val homepage: String?,

    @JsonProperty("in_production")
    val inProduction: Boolean,

    val languages: List<String>,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("last_air_date")
    val lastAirDate: LocalDate?,

    @JsonProperty("last_episode_to_air")
    val lastEpisodeToAir: TmdbTvEpisodeDetails?,

    @JsonProperty("next_episode_to_air")
    val nextEpisodeToAir: TmdbTvEpisodeDetails?,

    val networks: List<TmdbNetwork>,

    @JsonProperty("number_of_episodes")
    val numberOfEpisodes: Int,

    @JsonProperty("number_of_seasons")
    val numberOfSeasons: Int,

    @JsonProperty("origin_country")
    val originCountry: List<String>,

    @JsonProperty("original_language")
    val originalLanguage: String,

    @JsonProperty("original_name")
    val originalName: String,

    val popularity: Double,

    @JsonProperty("poster_path")
    val posterPath: String?,

    @JsonProperty("production_companies")
    val productionCompanies: List<TmdbProductionCompany>,

    @JsonProperty("production_countries")
    val productionCountries: List<TmdbProductionCountry>,

    val seasons: List<TmdbSeason>,

    @JsonProperty("spoken_languages")
    val spokenLanguages: List<TmdbSpokenLanguage>,

    val status: String?,

    val tagline: String?,

    val type: String?,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("vote_count")
    val voteCount: Int,

    val keywords: TmdbResultsListResponse<TmdbNamedEntity>,

    val credits: TmdbCredits,

    val images: TmdbImages,

    @JsonProperty("content_ratings")
    val contentRatings: TmdbResultsListResponse<TmdbContentRating>,

    @JsonProperty("external_ids")
    val externalIds: TmdbExternalIds,

    @JsonProperty("episode_groups")
    val episodeGroups: TmdbResultsListResponse<TmdbEpisodeGroupSummary> = TmdbResultsListResponse(emptyList()),
) : TmdbIds {

    override val imdbId: String?
        get() = externalIds.imdbId
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbSeason(
    val id: Int,

    val name: String,

    val overview: String,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("air_date")
    val airDate: LocalDate?,

    @JsonProperty("episode_count")
    val episodeCount: Int,

    @JsonProperty("poster_path")
    val posterPath: String?,

    @JsonProperty("season_number")
    val seasonNumber: Int,

    @JsonProperty("vote_average")
    val voteAverage: Double,
)
