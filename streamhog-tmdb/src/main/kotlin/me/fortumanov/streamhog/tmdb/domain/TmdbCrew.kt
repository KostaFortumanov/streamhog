package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbCrew(
    val id: Int,

    val name: String,

    @JsonProperty("original_name")
    val originalName: String,

    val job: String,

    val department: String?,

    @JsonProperty("known_for_department")
    val knownForDepartment: String?,

    val gender: Int?,

    val adult: Boolean,

    @JsonProperty("credit_id")
    val creditId: String?,

    val popularity: Double,

    @JsonProperty("profile_path")
    val profilePath: String?,
)

