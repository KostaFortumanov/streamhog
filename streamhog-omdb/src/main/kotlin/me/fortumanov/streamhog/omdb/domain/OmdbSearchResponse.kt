package me.fortumanov.streamhog.omdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class OmdbSearchResponse(
    @JsonProperty("Search")
    val search: List<OmdbSearchItem>,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OmdbSearchItem(
    @JsonProperty("Title")
    val title: String,

    @JsonProperty("Year")
    val year: String,

    @JsonProperty("imdbID")
    val imdbId: String,

    @JsonProperty("Type")
    val type: String,

    @JsonProperty("Poster")
    val poster: String,
)

