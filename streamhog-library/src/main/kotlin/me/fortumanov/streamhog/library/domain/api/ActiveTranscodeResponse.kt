package me.fortumanov.streamhog.library.domain.api

data class ActiveTranscodeResponse(
    val running: Boolean,
    val finished: Boolean,
    val positionMillis: Long,
    val speed: Double?,
    val fps: Double?,
)
