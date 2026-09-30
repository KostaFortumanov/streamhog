package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.playback.StreamAction

data class PlaybackAudioInfo(
    val action: StreamAction,
    val codec: String,
    val profile: String?,
    val channels: Int?,
    val encoder: String?,
    val outputChannels: Int?,
    val bitrate: String?,
)
