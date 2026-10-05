package me.fortumanov.streamhog.opensubtitles.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class OpenSubtitlesDownloadResponse(
    val link: String,

    @JsonProperty("file_name")
    val fileName: String?,

    val remaining: Int?,
)
