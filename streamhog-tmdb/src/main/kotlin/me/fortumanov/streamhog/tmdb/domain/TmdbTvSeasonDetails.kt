package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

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

    val episodes: List<TmdbTvEpisodeDetails>,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("poster_path")
    val posterPath: String?,

    val networks: List<TmdbNetwork>,
) {

    val imageUrl: String?
        get() = posterPath?.let { "${TmdbUrls.BASE_IMAGE_URL}$posterPath" }
}
