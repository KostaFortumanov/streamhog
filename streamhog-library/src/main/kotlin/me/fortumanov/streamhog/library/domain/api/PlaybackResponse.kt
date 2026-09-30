package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.playback.PlaybackMethod
import me.fortumanov.streamhog.library.domain.playback.StreamAction
import me.fortumanov.streamhog.library.domain.playback.TranscodeReason

data class PlaybackResponse(
    val method: PlaybackMethod,
    val url: String,
    val sessionId: String?,
    val videoAction: StreamAction,
    val audioAction: StreamAction,
    val audioStreamId: Long?,
    val burnInSubtitleStreamId: Long?,
    val reasons: List<TranscodeReason>,
    val container: String,
    val bitrate: Long,
    val video: PlaybackVideoInfo,
    val audio: PlaybackAudioInfo?,
)
