package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.playback.PlaybackState
import java.time.Instant

data class ActivePlaybackResponse(
    val id: String,
    val sessionId: Long,
    val username: String,
    val deviceName: String,
    val media: ActivityMediaResponse,
    val state: PlaybackState,
    val positionMillis: Long,
    val startedAt: Instant,
    val audioTrack: String?,
    val subtitleTrack: String?,
    val playback: PlaybackResponse?,
    val transcode: ActiveTranscodeResponse?,
)
