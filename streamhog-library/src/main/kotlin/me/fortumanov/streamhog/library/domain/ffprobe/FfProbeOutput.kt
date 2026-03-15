package me.fortumanov.streamhog.library.domain.ffprobe

data class FfProbeOutput(
    val streams: List<FfProbeStream> = emptyList(),
    val chapters: List<FfProbeChapter> = emptyList(),
    val format: FfProbeFormat,
)
