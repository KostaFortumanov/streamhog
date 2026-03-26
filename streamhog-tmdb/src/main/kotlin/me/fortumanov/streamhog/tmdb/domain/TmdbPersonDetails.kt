package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbPersonDetails(
    override val id: Int,

    val name: String,

    val biography: String?,

    @JsonFormat(pattern = "yyyy-MM-dd")
    val birthday: LocalDate?,

    @JsonFormat(pattern = "yyyy-MM-dd")
    val deathday: LocalDate?,

    val gender: Int?,

    val homepage: String?,

    @JsonProperty("imdb_id")
    override val imdbId: String?,

    @JsonProperty("known_for_department")
    val knownForDepartment: String?,

    @JsonProperty("place_of_birth")
    val placeOfBirth: String?,

    val popularity: Double,

    @JsonProperty("profile_path")
    val profilePath: String?,
) : TmdbIds {

    val url: String?
        get() = profilePath?.let {
            "${TmdbUrls.BASE_IMAGE_URL}$it"
        }
}
