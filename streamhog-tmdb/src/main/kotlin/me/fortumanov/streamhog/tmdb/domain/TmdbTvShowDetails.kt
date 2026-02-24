package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

// TODO separate classes and remove not needed fields

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbTvShowDetails(
    val adult: Boolean,
    @JsonProperty("backdrop_path")
    val backdropPath: String?,
    @JsonProperty("created_by")
    val createdBy: List<TmdbCreatedBy>,
    @JsonProperty("episode_run_time")
    val episodeRunTime: List<Int>,
    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("first_air_date")
    val firstAirDate: LocalDate?,
    val genres: List<TmdbGenre>,
    val homepage: String?,
    val id: Long,
    @JsonProperty("in_production")
    val inProduction: Boolean,
    val languages: List<String>,
    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("last_air_date")
    val lastAirDate: LocalDate?,
    @JsonProperty("last_episode_to_air")
    val lastEpisodeToAir: TmdbEpisodeToAir?,
    val name: String,
    @JsonProperty("next_episode_to_air")
    val nextEpisodeToAir: TmdbEpisodeToAir?,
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
    val overview: String,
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
    val status: String,
    val tagline: String,
    val type: String,
    @JsonProperty("vote_average")
    val voteAverage: Double,
    @JsonProperty("vote_count")
    val voteCount: Int,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbCreatedBy(
    val id: Long,
    @JsonProperty("credit_id")
    val creditId: String,
    val name: String,
    val gender: Int?,
    @JsonProperty("profile_path")
    val profilePath: String?,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbGenre(
    val id: Long,
    val name: String,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbEpisodeToAir(
    val id: Long,
    val name: String,
    val overview: String,
    @JsonProperty("vote_average")
    val voteAverage: Double,
    @JsonProperty("vote_count")
    val voteCount: Int,
    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("air_date")
    val airDate: LocalDate?,
    @JsonProperty("episode_number")
    val episodeNumber: Int,
    @JsonProperty("episode_type")
    val episodeType: String?,
    @JsonProperty("production_code")
    val productionCode: String,
    val runtime: Int?,
    @JsonProperty("season_number")
    val seasonNumber: Int,
    @JsonProperty("show_id")
    val showId: Long,
    @JsonProperty("still_path")
    val stillPath: String?,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbNetwork(
    val id: Long,
    val name: String,
    @JsonProperty("logo_path")
    val logoPath: String?,
    @JsonProperty("origin_country")
    val originCountry: String,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbProductionCompany(
    val id: Long,
    @JsonProperty("logo_path")
    val logoPath: String?,
    val name: String,
    @JsonProperty("origin_country")
    val originCountry: String,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbProductionCountry(
    @JsonProperty("iso_3166_1")
    val iso31661: String,
    val name: String,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbSeason(
    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("air_date")
    val airDate: LocalDate?,
    @JsonProperty("episode_count")
    val episodeCount: Int,
    val id: Long,
    val name: String,
    val overview: String,
    @JsonProperty("poster_path")
    val posterPath: String?,
    @JsonProperty("season_number")
    val seasonNumber: Int,
    @JsonProperty("vote_average")
    val voteAverage: Double,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbSpokenLanguage(
    @JsonProperty("english_name")
    val englishName: String,
    @JsonProperty("iso_639_1")
    val iso6391: String,
    val name: String,
)
