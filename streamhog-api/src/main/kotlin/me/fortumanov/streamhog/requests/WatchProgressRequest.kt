package me.fortumanov.streamhog.requests

import me.fortumanov.streamhog.library.domain.playback.PlaybackState

data class WatchProgressRequest(
    val playbackPositionMillis: Long,
    val audioId: Long?,
    val subtitleId: Long?,
    val state: PlaybackState?,
)
