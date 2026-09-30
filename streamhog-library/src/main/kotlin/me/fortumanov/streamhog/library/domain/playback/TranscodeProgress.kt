package me.fortumanov.streamhog.library.domain.playback

data class TranscodeProgress(
    val frame: Long?,
    val fps: Double?,
    val outTimeMillis: Long?,
    val speed: Double?,
    val finished: Boolean,
)
