package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

// TODO separate classes and remove not needed fields, combine similar classes

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbTvSeasonDetails(
    val id: Int,

    val name: String,

    val overview: String,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("air_date")
    val airDate: LocalDate?,

    @JsonProperty("season_number")
    val seasonNumber: Int,

    val episodes: List<TmdbTvSeasonEpisode>,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("poster_path")
    val posterPath: String?,

    val networks: List<TmdbNetwork>,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbTvSeasonEpisode(
    val id: Int,

    val name: String,

    val overview: String,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("air_date")
    val airDate: LocalDate?,

    @JsonProperty("show_id")
    val showId: Int,

    @JsonProperty("season_number")
    val seasonNumber: Int,

    @JsonProperty("episode_number")
    val episodeNumber: Int,

    @JsonProperty("episode_type")
    val episodeType: String?,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("vote_count")
    val voteCount: Int,

    val crew: List<TmdbCrew>,

    @JsonProperty("guest_stars")
    val guestStars: List<TmdbCast>,

    val runtime: Int?,

    @JsonProperty("production_code")
    val productionCode: String?,

    @JsonProperty("still_path")
    val stillPath: String?,
)
