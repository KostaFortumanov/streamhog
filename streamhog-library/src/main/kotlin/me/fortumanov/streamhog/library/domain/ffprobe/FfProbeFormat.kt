package me.fortumanov.streamhog.library.domain.ffprobe

import com.fasterxml.jackson.annotation.JsonProperty

data class FfProbeFormat(
    @JsonProperty("format_name")
    val formatName: String,

    val duration: String? = null,

    val size: String? = null,

    @JsonProperty("bit_rate")
    val bitrate: String? = null,
)
