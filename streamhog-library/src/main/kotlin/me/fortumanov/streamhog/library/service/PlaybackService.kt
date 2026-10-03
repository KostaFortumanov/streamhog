package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.domain.HardwareAcceleration
import me.fortumanov.streamhog.configuration.domain.ToneMappingMode
import me.fortumanov.streamhog.configuration.service.TranscodingAudioConfiguration
import me.fortumanov.streamhog.configuration.service.TranscodingVideoConfiguration
import me.fortumanov.streamhog.library.domain.VideoRange
import me.fortumanov.streamhog.library.domain.api.PlaybackAudioInfo
import me.fortumanov.streamhog.library.domain.api.PlaybackResponse
import me.fortumanov.streamhog.library.domain.api.PlaybackVideoInfo
import me.fortumanov.streamhog.library.domain.api.TranscodeStatusResponse
import me.fortumanov.streamhog.library.domain.playback.ClientCapabilities
import me.fortumanov.streamhog.library.domain.playback.PlaybackDecision
import me.fortumanov.streamhog.library.domain.playback.PlaybackMethod
import me.fortumanov.streamhog.library.domain.playback.StreamAction
import me.fortumanov.streamhog.library.repository.MediaItemRepository
import me.fortumanov.streamhog.library.repository.MediaItemStreamRepository
import me.fortumanov.streamhog.library.transcode.TranscodeSession
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import kotlin.io.path.Path
import kotlin.io.path.extension

@Service
class PlaybackService(
    private val mediaItemRepository: MediaItemRepository,
    private val mediaItemStreamRepository: MediaItemStreamRepository,
    private val decisionService: PlaybackDecisionService,
    private val transcodeSessionService: TranscodeSessionService,
    private val commandBuilder: FfMpegCommandBuilder,
    private val videoConfiguration: TranscodingVideoConfiguration,
    private val audioConfiguration: TranscodingAudioConfiguration,
) {

    fun createPlayback(
        mediaItemId: Long,
        user: StreamhogUser,
        capabilities: ClientCapabilities,
        audioStreamId: Long?,
        subtitleStreamId: Long?,
        startPositionMillis: Long,
    ): PlaybackResponse? = mediaItemRepository.findByIdOrNull(mediaItemId)?.let { mediaItem ->
        val streams = mediaItemStreamRepository.findByMediaItemId(mediaItemId)
        val decision = decisionService.decide(mediaItem, streams, capabilities, audioStreamId, subtitleStreamId)

        when (decision.method) {
            PlaybackMethod.DIRECT -> playbackResponse(decision, "/api/video/$mediaItemId/stream", sessionId = null)

            PlaybackMethod.TRANSCODE -> {
                val session = transcodeSessionService.create(decision, user.id, startPositionMillis)
                playbackResponse(
                    // the session may have fallen back to transcoding video when keyframes aren't available
                    decision = session.decision,
                    url = "/api/transcode/${session.id}/${TranscodeSession.PLAYLIST}",
                    sessionId = session.id.toString(),
                )
            }
        }
    }

    fun transcodeStatus(session: TranscodeSession): TranscodeStatusResponse {
        session.collectCompletedSegments()
        val job = session.job
        return TranscodeStatusResponse(
            sessionId = session.id.toString(),
            mediaItemId = session.decision.mediaItem.id,
            videoAction = session.decision.videoAction,
            audioAction = session.decision.audioAction,
            reasons = session.decision.reasons.toList(),
            segmentCount = session.plan.count,
            completedSegments = session.segments.keys.sorted(),
            jobStartSegment = job?.startSegment,
            running = job?.running ?: false,
            exitCode = job?.exitCode,
            positionMillis = job?.positionSeconds()?.let { (it * 1000).toLong() },
            progress = job?.progress(),
            errors = job?.errors().orEmpty(),
        )
    }

    private fun playbackResponse(decision: PlaybackDecision, url: String, sessionId: String?) = PlaybackResponse(
        method = decision.method,
        url = url,
        sessionId = sessionId,
        videoAction = decision.videoAction,
        audioAction = decision.audioAction,
        audioStreamId = decision.audioStream?.id,
        burnInSubtitleStreamId = burnInSubtitle(decision)?.id,
        reasons = decision.reasons.toList(),
        container = Path(decision.mediaItem.path).extension.lowercase(),
        bitrate = decision.mediaItem.totalBitrate,
        video = videoInfo(decision),
        audio = audioInfo(decision),
    )

    private fun burnInSubtitle(decision: PlaybackDecision) =
        decision.burnInSubtitleStream?.takeIf { decision.method == PlaybackMethod.TRANSCODE }

    private fun videoInfo(decision: PlaybackDecision): PlaybackVideoInfo = with(decision.videoStream) {
        val transcode = decision.videoAction == StreamAction.TRANSCODE
        val outputSize = if (transcode) commandBuilder.outputSize(this) else width?.let { w -> height?.let { w to it } }
        val vaapi = transcode && videoConfiguration.hardwareAcceleration == HardwareAcceleration.VAAPI

        PlaybackVideoInfo(
            action = decision.videoAction,
            codec = codec,
            profile = profile,
            width = width,
            height = height,
            bitDepth = bitDepth,
            hdr = videoRange == VideoRange.HDR,
            encoder = videoConfiguration.hardwareAcceleration.encoder.takeIf { transcode },
            outputWidth = outputSize?.first,
            outputHeight = outputSize?.second,
            hardwareAcceleration = if (transcode) videoConfiguration.hardwareAcceleration else HardwareAcceleration.NONE,
            hardwareDecode = vaapi && commandBuilder.canDecodeInHardware(this),
            toneMapping = if (transcode) commandBuilder.toneMapping(this) else ToneMappingMode.NONE,
            burnInSubtitle = burnInSubtitle(decision)?.let { it.title ?: it.language ?: it.codec },
        )
    }

    private fun audioInfo(decision: PlaybackDecision): PlaybackAudioInfo? = decision.audioStream?.let { stream ->
        val transcode = decision.audioAction == StreamAction.TRANSCODE
        val maxChannels = audioConfiguration.maxChannels
        PlaybackAudioInfo(
            action = decision.audioAction,
            codec = stream.codec,
            profile = stream.profile,
            channels = stream.channels,
            encoder = audioConfiguration.encoder.takeIf { transcode },
            outputChannels = if (transcode) stream.channels?.coerceAtMost(maxChannels) else stream.channels,
            bitrate = audioConfiguration.bitrate.takeIf { transcode },
        )
    }
}
