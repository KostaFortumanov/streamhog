package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.configuration.domain.SubtitleEdgeStyle
import me.fortumanov.streamhog.configuration.domain.SubtitleFontSize

data class ClientSettingsResponse(
    val progressReportIntervalSeconds: Int,
    val seekBackSeconds: Int,
    val seekForwardSeconds: Int,
    val autoplayEnabled: Boolean,
    val idleCheckEnabled: Boolean,
    val idleCheckMinutes: Int,
    val idleCheckEpisodes: Int,
    val subtitleFontSize: SubtitleFontSize,
    val subtitleTextColor: String,
    val subtitleBackgroundColor: String,
    val subtitleBackgroundOpacity: Int,
    val subtitleEdgeStyle: SubtitleEdgeStyle,
)
