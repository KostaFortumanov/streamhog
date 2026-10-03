package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.playback.*
import org.springframework.stereotype.Service
import kotlin.io.path.Path
import kotlin.io.path.extension

@Service
class PlaybackDecisionService(
    private val conditionEvaluator: CapabilityConditionEvaluator,
    private val transcodingConfiguration: TranscodingConfiguration,
) {

    fun decide(
        mediaItem: MediaItem,
        streams: List<MediaItemStream>,
        capabilities: ClientCapabilities,
        audioStreamId: Long?,
        subtitleStreamId: Long?,
    ): PlaybackDecision {
        val videoStream = streams.filter { it.type == MediaStreamType.VIDEO }.minByOrNull { it.index }
            ?: throw IllegalArgumentException("Media item [${mediaItem.id}] has no video stream")
        val audioStreams = streams.filter { it.type == MediaStreamType.AUDIO }.sortedBy { it.index }
        val audioStream = audioStreams.firstOrNull { it.id == audioStreamId }
            ?: audioStreams.firstOrNull { it.default }
            ?: audioStreams.firstOrNull()
        val burnInSubtitleStream = streams.firstOrNull {
            it.id == subtitleStreamId && it.type == MediaStreamType.SUBTITLE && it.codec in IMAGE_SUBTITLE_CODECS
        }

        val containerSupported = containers(mediaItem).any { container ->
            capabilities.containers.any { it.equals(container, ignoreCase = true) }
        }
        val videoSupported =
            conditionEvaluator.isSupported(capabilities.videoCodecs, VideoConditionContext.of(videoStream))
        val bitrateSupported = capabilities.maxBitrate == null || mediaItem.totalBitrate <= capabilities.maxBitrate
        val audioSupported = audioStream == null ||
                conditionEvaluator.isSupported(capabilities.audioCodecs, AudioConditionContext.of(audioStream))
        val audioTrackPlayable = audioStream == null || audioStream == audioStreams.first()

        val reasons = buildSet {
            if (!containerSupported) add(TranscodeReason.CONTAINER_NOT_SUPPORTED)
            if (!videoSupported) add(TranscodeReason.VIDEO_CODEC_NOT_SUPPORTED)
            if (!bitrateSupported) add(TranscodeReason.BITRATE_TOO_HIGH)
            if (!audioSupported) add(TranscodeReason.AUDIO_CODEC_NOT_SUPPORTED)
            if (!audioTrackPlayable) add(TranscodeReason.AUDIO_TRACK_NOT_DEFAULT)
            if (burnInSubtitleStream != null) add(TranscodeReason.SUBTITLE_BURN_IN)
        }

        val transcode = reasons.isNotEmpty() && capabilities.hls
        val copyVideo = videoSupported && bitrateSupported && burnInSubtitleStream == null &&
                videoStream.codec in transcodingConfiguration.copyVideoCodecs
        val copyAudio = audioSupported && audioStream?.codec in transcodingConfiguration.copyAudioCodecs

        return PlaybackDecision(
            method = if (transcode) PlaybackMethod.TRANSCODE else PlaybackMethod.DIRECT,
            mediaItem = mediaItem,
            videoStream = videoStream,
            audioStream = audioStream,
            burnInSubtitleStream = burnInSubtitleStream,
            videoAction = if (!transcode || copyVideo) StreamAction.COPY else StreamAction.TRANSCODE,
            audioAction = if (!transcode || copyAudio) StreamAction.COPY else StreamAction.TRANSCODE,
            reasons = reasons,
        )
    }

    private fun containers(mediaItem: MediaItem): Set<String> {
        val fromExtension = when (Path(mediaItem.path).extension.lowercase()) {
            "mkv" -> "matroska"
            "mp4", "m4v", "mov" -> "mp4"
            "webm" -> "webm"
            "avi" -> "avi"
            "ts", "m2ts" -> "mpegts"
            else -> null
        }
        return fromExtension?.let(::setOf) ?: mediaItem.container.split(",").map { it.trim() }.toSet()
    }

    companion object {

        val IMAGE_SUBTITLE_CODECS = setOf("hdmv_pgs_subtitle", "dvd_subtitle", "dvb_subtitle", "xsub")
    }
}
