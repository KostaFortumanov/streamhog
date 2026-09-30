package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.configuration.HardwareAcceleration
import me.fortumanov.streamhog.library.configuration.ToneMappingMode
import me.fortumanov.streamhog.library.domain.playback.StreamAction

data class PlaybackVideoInfo(
    val action: StreamAction,
    val codec: String,
    val profile: String?,
    val width: Int?,
    val height: Int?,
    val bitDepth: Int?,
    val hdr: Boolean,
    val encoder: String?,
    val outputWidth: Int?,
    val outputHeight: Int?,
    val hardwareAcceleration: HardwareAcceleration,
    val hardwareDecode: Boolean,
    val toneMapping: ToneMappingMode,
    val burnInSubtitle: String?,
)
