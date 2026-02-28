package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbNetwork(
    val id: Int,

    val name: String,

    @JsonProperty("logo_path")
    val logoPath: String?,

    @JsonProperty("origin_country")
    val originCountry: String?,
)
