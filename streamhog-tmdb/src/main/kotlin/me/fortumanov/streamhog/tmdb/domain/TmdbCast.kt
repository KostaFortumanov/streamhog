package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbCast(
    val id: Int,

    val name: String,

    @JsonProperty("original_name")
    val originalName: String?,

    val character: String,

    @JsonProperty("known_for_department")
    val knownForDepartment: String?,

    val order: Int,

    val gender: Int,

    val adult: Boolean,

    @JsonProperty("credit_id")
    val creditId: String?,

    val popularity: Double,

    @JsonProperty("profile_path")
    val profilePath: String?,
)
