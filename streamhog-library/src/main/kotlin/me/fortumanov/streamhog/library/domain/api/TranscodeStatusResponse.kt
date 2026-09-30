package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.playback.StreamAction
import me.fortumanov.streamhog.library.domain.playback.TranscodeProgress
import me.fortumanov.streamhog.library.domain.playback.TranscodeReason

data class TranscodeStatusResponse(
    val sessionId: String,
    val mediaItemId: Long,
    val videoAction: StreamAction,
    val audioAction: StreamAction,
    val reasons: List<TranscodeReason>,
    val segmentCount: Int,
    val completedSegments: List<Int>,
    val jobStartSegment: Int?,
    val running: Boolean,
    val exitCode: Int?,
    val positionMillis: Long?,
    val progress: TranscodeProgress?,
    val errors: List<String>,
)
