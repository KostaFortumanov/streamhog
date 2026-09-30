package me.fortumanov.streamhog.requests

import me.fortumanov.streamhog.library.domain.playback.ClientCapabilities

data class PlaybackRequest(
    val capabilities: ClientCapabilities,
    val audioStreamId: Long?,
    val subtitleStreamId: Long?,
    val startPositionMillis: Long = 0,
)
