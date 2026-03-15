package me.fortumanov.streamhog.library.domain.ffprobe

import com.fasterxml.jackson.annotation.JsonProperty

data class FfProbeChapter(
    @JsonProperty("start_time")
    val startTime: String,

    val tags: Map<String, String> = emptyMap(),
)
