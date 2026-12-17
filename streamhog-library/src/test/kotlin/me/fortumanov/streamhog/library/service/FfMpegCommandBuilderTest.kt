package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.configuration.domain.HardwareAcceleration
import me.fortumanov.streamhog.configuration.domain.SoftwarePreset
import me.fortumanov.streamhog.configuration.domain.ToneMappingMode
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.VideoRange
import me.fortumanov.streamhog.library.domain.playback.PlaybackDecision
import me.fortumanov.streamhog.library.domain.playback.PlaybackMethod
import me.fortumanov.streamhog.library.domain.playback.SegmentPlan
import me.fortumanov.streamhog.library.domain.playback.StreamAction
import me.fortumanov.streamhog.library.service.PlaybackFixtures.h264
import me.fortumanov.streamhog.library.service.PlaybackFixtures.mediaItem
import me.fortumanov.streamhog.library.service.PlaybackFixtures.stream
import me.fortumanov.streamhog.library.service.TranscodingFixtures.commandBuilder
import me.fortumanov.streamhog.library.service.TranscodingFixtures.videoConfiguration
import java.nio.file.Path

class FfMpegCommandBuilderTest : FunSpec({

    val builder = commandBuilder()
    val mediaItem = mediaItem()
    val video = h264(mediaItem)
    val audio = stream(20, 1, MediaStreamType.AUDIO, "dts", mediaItem, channels = 6)
    val plan = SegmentPlan(listOf(0.0, 6.0, 12.0, 18.0, 20.0))
    val directory = Path.of("/tmp/session/job-0")

    fun decision(videoAction: StreamAction, audioAction: StreamAction) = PlaybackDecision(
        method = PlaybackMethod.TRANSCODE,
        mediaItem = mediaItem,
        videoStream = video,
        audioStream = audio,
        burnInSubtitleStream = null,
        videoAction = videoAction,
        audioAction = audioAction,
        reasons = emptySet(),
    )

    fun List<String>.valueOf(flag: String) = this[indexOf(flag) + 1]

    test("should transcode from segment start with relative cut times") {
        val command = builder.build(decision(StreamAction.TRANSCODE, StreamAction.TRANSCODE), plan, 1, directory)

        command.valueOf("-ss") shouldBe "6.000000"
        command.valueOf("-output_ts_offset") shouldBe "6.000000"
        command.valueOf("-t") shouldBe "14.000000"
        command.valueOf("-filter_complex") shouldBe "[0:0]format=yuv420p,tpad=stop_mode=clone:stop=-1[vout]"
        command.valueOf("-c:v") shouldBe "libx264"
        command.valueOf("-force_key_frames") shouldBe "6.000000,12.000000"
        command.valueOf("-segment_times") shouldBe "6.000000,12.000000"
        command.valueOf("-segment_start_number") shouldBe "1"
        command.valueOf("-c:a") shouldBe "aac"
        command.valueOf("-ac") shouldBe "2"
        command.last() shouldBe "/tmp/session/job-0/%d.ts"
        command shouldContainInOrder listOf("-progress", "pipe:1")
    }

    test("should seek past keyframe when copying video") {
        val keyframes = listOf(0.0, 6.0, 8.0, 12.0)
        val command = builder.build(decision(StreamAction.COPY, StreamAction.COPY), plan, 1, directory, keyframes)

        command.valueOf("-ss") shouldBe "6.200000"
        command.valueOf("-output_ts_offset") shouldBe "6.200000"
        command.valueOf("-segment_times") shouldBe "6.000000,12.000000"
        command shouldContainInOrder listOf("-c:v", "copy")
        command shouldContainInOrder listOf("-c:a", "copy", "-copypriorss:a", "0")
        command shouldNotContain "-force_key_frames"
        command shouldNotContain "-filter_complex"
    }

    test("should use half the gap when next keyframe is close") {
        val command = builder.build(decision(StreamAction.COPY, StreamAction.COPY), plan, 1, directory, listOf(6.0, 6.1))
        command.valueOf("-ss") shouldBe "6.050000"
    }

    test("should derive software encoder arguments from quality and preset") {
        val command = commandBuilder(videoConfiguration(quality = 18, softwarePreset = SoftwarePreset.SLOW))
            .build(decision(StreamAction.TRANSCODE, StreamAction.COPY), plan, 0, directory)

        command shouldContainInOrder listOf(
            "-map", "[vout]", "-c:v", "libx264", "-preset", "slow", "-crf", "18", "-profile:v", "high", "-force_key_frames",
        )
        command shouldNotContain "-qp"
    }

    test("should append extra encoder arguments after the generated ones") {
        val command = commandBuilder(videoConfiguration(extraEncoderArgs = listOf("-tune", "film")))
            .build(decision(StreamAction.TRANSCODE, StreamAction.COPY), plan, 0, directory)

        command shouldContainInOrder listOf("-crf", "23", "-profile:v", "high", "-tune", "film", "-force_key_frames")
    }

    test("should omit cut times for last segment") {
        val command = builder.build(decision(StreamAction.TRANSCODE, StreamAction.COPY), plan, 3, directory)
        command shouldNotContain "-segment_times"
        command shouldNotContain "-force_key_frames"
        command.valueOf("-segment_time") shouldBe "3.000000"
    }

    val vaapiBuilder = commandBuilder(
        videoConfiguration(hardwareAcceleration = HardwareAcceleration.VAAPI)
    )
    val hevc = stream(
        11, 0, MediaStreamType.VIDEO, "hevc", mediaItem,
        profile = "Main 10", width = 3840, height = 2160, bitDepth = 10, pixelFormat = "yuv420p10le",
    )

    test("should decode, scale and encode on the gpu with vaapi") {
        val command = vaapiBuilder.build(
            decision(StreamAction.TRANSCODE, StreamAction.COPY).copy(videoStream = hevc), plan, 0, directory,
        )

        command shouldContainInOrder listOf(
            "-init_hw_device", "vaapi=va:/dev/dri/renderD128", "-filter_hw_device", "va",
            "-hwaccel", "vaapi", "-hwaccel_device", "va", "-hwaccel_output_format", "vaapi",
            "-ss", "0.000000", "-i", "/media/movie.mkv",
        )
        command.valueOf("-filter_complex") shouldBe "[0:0]scale_vaapi=w=1920:h=1080:format=nv12,tpad=stop_mode=clone:stop=-1[vout]"
        command shouldContainInOrder listOf("-c:v", "h264_vaapi", "-qp", "23", "-profile:v", "high", "-force_key_frames")
    }

    test("should burn in image subtitles on the gpu with vaapi") {
        val subtitle = stream(30, 3, MediaStreamType.SUBTITLE, "hdmv_pgs_subtitle", mediaItem)
        val command = vaapiBuilder.build(
            decision(StreamAction.TRANSCODE, StreamAction.COPY).copy(videoStream = hevc, burnInSubtitleStream = subtitle),
            plan, 0, directory,
        )

        command shouldContainInOrder listOf("-i", "/media/movie.mkv", "-ss", "0.000000", "-i", "/media/movie.mkv")
        command.valueOf("-filter_complex") shouldBe
                "[0:0]scale_vaapi=w=1920:h=1080:format=nv12,tpad=stop_mode=clone:stop=-1[base];" +
                "[1:3]format=bgra,hwupload,scale_vaapi=w=1920:h=1080[sub];" +
                "[base][sub]overlay_vaapi=eof_action=pass:repeatlast=0[vout]"
    }

    test("should decode in software and upload when the gpu can't decode") {
        val tenBitH264 = h264(mediaItem).copy(bitDepth = 10, profile = "High 10")
        val mpeg4 = stream(12, 0, MediaStreamType.VIDEO, "mpeg4", mediaItem, width = 720, height = 480)

        listOf(tenBitH264, mpeg4).forEach { video ->
            val command = vaapiBuilder.build(
                decision(StreamAction.TRANSCODE, StreamAction.COPY).copy(videoStream = video), plan, 0, directory,
            )
            command shouldContainInOrder listOf("-init_hw_device", "vaapi=va:/dev/dri/renderD128")
            command shouldNotContain "-hwaccel"
            command.valueOf("-filter_complex") shouldBe
                    "[0:0]format=nv12,hwupload,scale_vaapi=w=${video.width}:h=${video.height}:format=nv12,tpad=stop_mode=clone:stop=-1[vout]"
        }
    }

    test("should not use the gpu when copying video") {
        val command = vaapiBuilder.build(decision(StreamAction.COPY, StreamAction.TRANSCODE), plan, 0, directory)
        command shouldNotContain "-init_hw_device"
        command shouldNotContain "-hwaccel"
    }

    test("should scale down in software") {
        val command = builder.build(
            decision(StreamAction.TRANSCODE, StreamAction.COPY).copy(videoStream = hevc), plan, 0, directory,
        )
        command.valueOf("-filter_complex") shouldBe "[0:0]scale=-2:1080,format=yuv420p,tpad=stop_mode=clone:stop=-1[vout]"
    }

    test("should burn in image subtitles read through a second input") {
        val subtitle = stream(30, 3, MediaStreamType.SUBTITLE, "hdmv_pgs_subtitle", mediaItem)
        val command = builder.build(
            decision(StreamAction.TRANSCODE, StreamAction.COPY).copy(burnInSubtitleStream = subtitle),
            plan, 1, directory,
        )

        command shouldContainInOrder listOf("-ss", "6.000000", "-i", "/media/movie.mkv", "-ss", "6.000000", "-i", "/media/movie.mkv")
        command.valueOf("-filter_complex") shouldBe
                "[0:0]format=yuv420p,tpad=stop_mode=clone:stop=-1[base];[1:3]scale=1920:1080[sub];[base][sub]overlay=eof_action=pass:repeatlast=0[vout]"
    }

    fun toneMappingBuilder(acceleration: HardwareAcceleration, mode: ToneMappingMode) = commandBuilder(
        videoConfiguration(hardwareAcceleration = acceleration, toneMappingMode = mode)
    )
    val hdr = hevc.copy(videoRange = VideoRange.HDR)
    val libplaceboOptions = "colorspace=bt709:color_primaries=bt709:color_trc=bt709:range=tv"

    fun filterGraph(builder: FfMpegCommandBuilder, video: MediaItemStream, subtitle: MediaItemStream? = null) =
        builder.build(
            decision(StreamAction.TRANSCODE, StreamAction.COPY).copy(videoStream = video, burnInSubtitleStream = subtitle),
            plan, 0, directory,
        ).valueOf("-filter_complex")

    test("should tone map hdr with libplacebo between gpu scaling and encoding") {
        filterGraph(toneMappingBuilder(HardwareAcceleration.VAAPI, ToneMappingMode.LIBPLACEBO), hdr) shouldBe
                "[0:0]scale_vaapi=w=1920:h=1080:format=p010,hwdownload,format=p010," +
                "libplacebo=tonemapping=bt.2390:$libplaceboOptions:format=nv12,hwupload,tpad=stop_mode=clone:stop=-1[vout]"
    }

    test("should tone map hdr before burning in subtitles") {
        val subtitle = stream(30, 3, MediaStreamType.SUBTITLE, "hdmv_pgs_subtitle", mediaItem)
        filterGraph(toneMappingBuilder(HardwareAcceleration.VAAPI, ToneMappingMode.LIBPLACEBO), hdr, subtitle) shouldBe
                "[0:0]scale_vaapi=w=1920:h=1080:format=p010,hwdownload,format=p010," +
                "libplacebo=tonemapping=bt.2390:$libplaceboOptions:format=nv12,hwupload,tpad=stop_mode=clone:stop=-1[base];" +
                "[1:3]format=bgra,hwupload,scale_vaapi=w=1920:h=1080[sub];" +
                "[base][sub]overlay_vaapi=eof_action=pass:repeatlast=0[vout]"
    }

    test("should tone map hdr with tonemap_vaapi") {
        filterGraph(toneMappingBuilder(HardwareAcceleration.VAAPI, ToneMappingMode.VAAPI), hdr) shouldBe
                "[0:0]tonemap_vaapi=format=nv12:t=bt709:m=bt709:p=bt709,scale_vaapi=w=1920:h=1080,tpad=stop_mode=clone:stop=-1[vout]"
    }

    test("should tone map hdr with libplacebo in software") {
        filterGraph(toneMappingBuilder(HardwareAcceleration.NONE, ToneMappingMode.LIBPLACEBO), hdr) shouldBe
                "[0:0]libplacebo=tonemapping=bt.2390:w=1920:h=1080:$libplaceboOptions:format=yuv420p,tpad=stop_mode=clone:stop=-1[vout]"
    }

    test("should not tone map sdr video or use tonemap_vaapi without vaapi") {
        filterGraph(toneMappingBuilder(HardwareAcceleration.VAAPI, ToneMappingMode.LIBPLACEBO), hevc) shouldBe
                "[0:0]scale_vaapi=w=1920:h=1080:format=nv12,tpad=stop_mode=clone:stop=-1[vout]"
        filterGraph(toneMappingBuilder(HardwareAcceleration.NONE, ToneMappingMode.VAAPI), hdr) shouldBe
                "[0:0]scale=-2:1080,format=yuv420p,tpad=stop_mode=clone:stop=-1[vout]"
    }

    test("should add external image subtitle as second input") {
        val subtitle = stream(
            30, 0, MediaStreamType.SUBTITLE, "hdmv_pgs_subtitle", mediaItem, external = true, path = "/media/movie.sup",
        )
        val command = builder.build(
            decision(StreamAction.TRANSCODE, StreamAction.COPY).copy(burnInSubtitleStream = subtitle),
            plan, 2, directory,
        )

        command shouldContainInOrder listOf("-ss", "12.000000", "-i", "/media/movie.sup")
        command.valueOf("-filter_complex") shouldBe
                "[0:0]format=yuv420p,tpad=stop_mode=clone:stop=-1[base];[1:0]scale=1920:1080[sub];[base][sub]overlay=eof_action=pass:repeatlast=0[vout]"
    }
})
