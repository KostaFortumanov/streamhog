package me.fortumanov.streamhog.opensubtitles.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class OpenSubtitlesLoginResponse(
    val token: String,

    @JsonProperty("base_url")
    val baseUrl: String?,
)
