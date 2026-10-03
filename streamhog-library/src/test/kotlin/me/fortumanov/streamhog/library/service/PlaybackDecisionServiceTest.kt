package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.playback.*
import me.fortumanov.streamhog.library.service.PlaybackFixtures.h264
import me.fortumanov.streamhog.library.service.PlaybackFixtures.mediaItem
import me.fortumanov.streamhog.library.service.PlaybackFixtures.stream
import me.fortumanov.streamhog.library.service.TranscodingFixtures.transcodingConfiguration

class PlaybackDecisionServiceTest : FunSpec({

    val service = PlaybackDecisionService(CapabilityConditionEvaluator(), transcodingConfiguration())
    val mediaItem = mediaItem()
    val aac = stream(20, 1, MediaStreamType.AUDIO, "aac", mediaItem, channels = 2, default = true)
    val dts = stream(21, 2, MediaStreamType.AUDIO, "dts", mediaItem, channels = 6)
    val pgs = stream(30, 3, MediaStreamType.SUBTITLE, "hdmv_pgs_subtitle", mediaItem)
    val srt = stream(31, 4, MediaStreamType.SUBTITLE, "subrip", mediaItem)

    val capabilities = ClientCapabilities(
        containers = listOf("mp4", "matroska"),
        videoCodecs = listOf(CodecCapability("h264", listOf("level <= 51"))),
        audioCodecs = listOf(CodecCapability("aac"), CodecCapability("mp3")),
        hls = true,
    )

    fun decide(
        capabilities: ClientCapabilities,
        audioStreamId: Long? = null,
        subtitleStreamId: Long? = null,
        streams: List<MediaItemStream> = listOf(
            h264(mediaItem),
            aac,
            dts,
            pgs,
            srt,
        ),
    ) = service.decide(mediaItem, streams, capabilities, audioStreamId, subtitleStreamId)

    test("should direct play supported media") {
        val decision = decide(capabilities, subtitleStreamId = srt.id)
        decision.method shouldBe PlaybackMethod.DIRECT
        decision.reasons shouldBe emptySet()
        decision.audioStream shouldBe aac
    }

    test("should remux unsupported container") {
        val decision = decide(capabilities.copy(containers = listOf("mp4")))
        decision.method shouldBe PlaybackMethod.TRANSCODE
        decision.reasons shouldContainExactly setOf(TranscodeReason.CONTAINER_NOT_SUPPORTED)
        decision.videoAction shouldBe StreamAction.COPY
        decision.audioAction shouldBe StreamAction.COPY
    }

    test("should copy video and transcode unsupported audio") {
        val decision = decide(capabilities, audioStreamId = dts.id)
        decision.method shouldBe PlaybackMethod.TRANSCODE
        decision.reasons shouldContainExactly setOf(
            TranscodeReason.AUDIO_CODEC_NOT_SUPPORTED,
            TranscodeReason.AUDIO_TRACK_NOT_DEFAULT,
        )
        decision.audioStream shouldBe dts
        decision.videoAction shouldBe StreamAction.COPY
        decision.audioAction shouldBe StreamAction.TRANSCODE
    }

    test("should transcode video failing conditions") {
        val decision = decide(capabilities.copy(videoCodecs = listOf(CodecCapability("h264", listOf("level <= 31")))))
        decision.reasons shouldContainExactly setOf(TranscodeReason.VIDEO_CODEC_NOT_SUPPORTED)
        decision.videoAction shouldBe StreamAction.TRANSCODE
        decision.audioAction shouldBe StreamAction.COPY
    }

    test("should transcode unsupported hevc") {
        val hevc = stream(11, 0, MediaStreamType.VIDEO, "hevc", mediaItem, profile = "Main 10", level = 153)
        val decision = decide(capabilities, streams = listOf(hevc, aac))
        decision.reasons shouldContainExactly setOf(TranscodeReason.VIDEO_CODEC_NOT_SUPPORTED)
        decision.videoAction shouldBe StreamAction.TRANSCODE
    }

    test("should remux supported non first audio track") {
        val secondAac = stream(22, 2, MediaStreamType.AUDIO, "aac", mediaItem)
        val decision =
            decide(capabilities, audioStreamId = secondAac.id, streams = listOf(h264(mediaItem), aac, secondAac))
        decision.reasons shouldContainExactly setOf(TranscodeReason.AUDIO_TRACK_NOT_DEFAULT)
        decision.videoAction shouldBe StreamAction.COPY
        decision.audioAction shouldBe StreamAction.COPY
    }

    test("should burn in image subtitles") {
        val decision = decide(capabilities, subtitleStreamId = pgs.id)
        decision.reasons shouldContainExactly setOf(TranscodeReason.SUBTITLE_BURN_IN)
        decision.burnInSubtitleStream shouldBe pgs
        decision.videoAction shouldBe StreamAction.TRANSCODE
    }

    test("should direct play when client can't play hls") {
        val decision = decide(capabilities.copy(hls = false, containers = emptyList()))
        decision.method shouldBe PlaybackMethod.DIRECT
    }

    test("should transcode when bitrate exceeds client max") {
        val decision = decide(capabilities.copy(maxBitrate = 4_000_000))
        decision.reasons shouldContainExactly setOf(TranscodeReason.BITRATE_TOO_HIGH)
        decision.videoAction shouldBe StreamAction.TRANSCODE
    }
})
