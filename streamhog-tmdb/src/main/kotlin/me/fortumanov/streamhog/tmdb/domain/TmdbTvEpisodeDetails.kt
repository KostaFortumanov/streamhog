package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbTvEpisodeDetails(
    val id: Int,

    val name: String,

    val overview: String,

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonProperty("air_date")
    val airDate: LocalDate?,

    @JsonProperty("show_id")
    val showId: Int?,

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

    val runtime: Int,

    @JsonProperty("production_code")
    val productionCode: String?,

    @JsonProperty("still_path")
    val stillPath: String?,

    val crew: List<TmdbCrew> = listOf(),

    @JsonProperty("guest_stars")
    val guestStars: List<TmdbCast> = listOf(),
)
