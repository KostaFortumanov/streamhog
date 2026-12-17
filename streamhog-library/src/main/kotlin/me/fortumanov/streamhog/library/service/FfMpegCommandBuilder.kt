package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.domain.HardwareAcceleration
import me.fortumanov.streamhog.configuration.domain.ToneMappingMode
import me.fortumanov.streamhog.configuration.service.TranscodingAudioConfiguration
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.configuration.service.TranscodingVideoConfiguration
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.VideoRange
import me.fortumanov.streamhog.library.domain.playback.PlaybackDecision
import me.fortumanov.streamhog.library.domain.playback.SegmentPlan
import me.fortumanov.streamhog.library.domain.playback.StreamAction
import org.springframework.stereotype.Service
import java.nio.file.Path
import java.util.*
import kotlin.io.path.absolutePathString

@Service
class FfMpegCommandBuilder(
    private val transcodingConfiguration: TranscodingConfiguration,
    private val videoConfiguration: TranscodingVideoConfiguration,
    private val audioConfiguration: TranscodingAudioConfiguration,
) {

    fun build(
        decision: PlaybackDecision,
        plan: SegmentPlan,
        startSegment: Int,
        outputDirectory: Path,
        keyframes: List<Double>? = null,
    ): List<String> = buildList {
        val copyVideo = decision.videoAction == StreamAction.COPY
        val start = plan.start(startSegment)
        val seek = if (copyVideo) start + copySeekOffset(start, keyframes) else start
        val cutTimes = (startSegment + 1 until plan.count).map { format(plan.start(it) - start) }
        val videoStream = decision.videoStream
        val audioStream = decision.audioStream
        val subtitleStream = decision.burnInSubtitleStream

        val vaapi = !copyVideo && videoConfiguration.hardwareAcceleration == HardwareAcceleration.VAAPI
        val hardwareDecode = vaapi && canDecodeInHardware(videoStream)

        addAll(listOf(transcodingConfiguration.ffmpegPath, "-hide_banner", "-nostats", "-loglevel", "error", "-progress", "pipe:1"))
        if (vaapi) {
            addAll(listOf("-init_hw_device", "vaapi=va:${videoConfiguration.vaapiDevice}", "-filter_hw_device", "va"))
        }
        if (hardwareDecode) {
            addAll(listOf("-hwaccel", "vaapi", "-hwaccel_device", "va", "-hwaccel_output_format", "vaapi"))
        }
        addAll(listOf("-ss", format(seek), "-i", decision.mediaItem.path))

        val subtitleInput = subtitleStream?.let { stream ->
            val externalPath = stream.path?.takeIf { stream.external }
            addAll(listOf("-ss", format(seek), "-i", externalPath ?: decision.mediaItem.path))
            if (externalPath != null) "[1:0]" else "[1:${stream.index}]"
        }

        if (copyVideo) {
            addAll(listOf("-map", "0:${videoStream.index}", "-c:v", "copy"))
        } else {
            val filterGraph = if (vaapi) {
                vaapiFilterGraph(videoStream, subtitleInput, hardwareDecode)
            } else {
                softwareFilterGraph(videoStream, subtitleInput)
            }

            addAll(listOf("-filter_complex", filterGraph, "-map", "[vout]"))
            addAll(videoEncoderArgs(if (vaapi) HardwareAcceleration.VAAPI else HardwareAcceleration.NONE))
            if (cutTimes.isNotEmpty()) {
                addAll(listOf("-force_key_frames", cutTimes.joinToString(",")))
            }
        }

        if (audioStream != null) {
            addAll(listOf("-map", "0:${audioStream.index}"))
            if (decision.audioAction == StreamAction.COPY) {
                // copied packets start at the demuxer seek point, the keyframe before -ss, drop the ones before
                // -ss so audio doesn't start ahead of the (trimmed) video and shift the timeline of the player
                addAll(listOf("-c:a", "copy", "-copypriorss:a", "0"))
            } else {
                addAll(listOf("-c:a", audioConfiguration.encoder, "-b:a", audioConfiguration.bitrate))
                if ((audioStream.channels ?: 0) > audioConfiguration.maxChannels) {
                    addAll(listOf("-ac", "${audioConfiguration.maxChannels}"))
                }
            }
        } else {
            add("-an")
        }

        // bounds the padded video to the end of the last segment
        addAll(listOf("-t", format(plan.end(plan.count - 1) - seek)))
        addAll(listOf("-sn", "-dn", "-output_ts_offset", format(seek), "-muxdelay", "0", "-muxpreload", "0"))
        addAll(listOf("-f", "segment", "-segment_format", "mpegts"))
        if (cutTimes.isNotEmpty()) {
            addAll(listOf("-segment_times", cutTimes.joinToString(","), "-segment_time_delta", "0.05"))
        } else {
            // without cut times the segment muxer splits every 2s, the last segment must stay whole
            addAll(listOf("-segment_time", format(plan.end(plan.count - 1) - seek + 1)))
        }
        addAll(
            listOf(
                "-segment_start_number", "$startSegment",
                "-segment_list", outputDirectory.resolve(SEGMENT_LIST).absolutePathString(),
                "-segment_list_type", "csv",
                outputDirectory.resolve("%d.ts").absolutePathString(),
            )
        )
    }

    /** Scales (or tone maps) the video first, then burns in subtitles scaled to the output size. */
    private fun softwareFilterGraph(videoStream: MediaItemStream, subtitleInput: String?): String {
        val size = outputSize(videoStream)
        val maxHeight = videoConfiguration.maxHeight
        val filters = if (toneMapping(videoStream) == ToneMappingMode.LIBPLACEBO) {
            libplacebo(size, "yuv420p")
        } else {
            listOfNotNull(
                "scale=-2:$maxHeight".takeIf { (videoStream.height ?: 0) > maxHeight },
                "format=yuv420p",
            ).joinToString(",")
        }
        val video = "[0:${videoStream.index}]$filters,$PAD_VIDEO"

        return if (subtitleInput != null) {
            val subtitleScale = size?.let { [width, height] -> "scale=$width:$height" } ?: "null"
            "$video[base];$subtitleInput$subtitleScale[sub];[base][sub]overlay=eof_action=pass:repeatlast=0[vout]"
        } else {
            "$video[vout]"
        }
    }

    /**
     * Keeps frames on the GPU: decode (or upload after software decode), scale and convert to 8-bit NV12
     * with `scale_vaapi`, and burn in subtitles with `overlay_vaapi` after scaling them to the output size.
     *
     * libplacebo can't use ffmpeg's Vulkan device (fails to initialize with the Mesa drivers), so HDR frames
     * are scaled on the GPU, downloaded, tone mapped by libplacebo on its own Vulkan instance and uploaded again.
     */
    private fun vaapiFilterGraph(
        videoStream: MediaItemStream,
        subtitleInput: String?,
        hardwareDecode: Boolean,
    ): String {
        val size = outputSize(videoStream)
        val filters = when (toneMapping(videoStream)) {
            ToneMappingMode.LIBPLACEBO if hardwareDecode ->
                "${scaleVaapi(size, "p010")},hwdownload,format=p010,${libplacebo(null, "nv12")},hwupload"

            ToneMappingMode.LIBPLACEBO -> "${libplacebo(size, "nv12")},hwupload"

            ToneMappingMode.VAAPI -> (if (hardwareDecode) "" else "format=p010,hwupload,") +
                    "tonemap_vaapi=format=nv12:t=bt709:m=bt709:p=bt709,${scaleVaapi(size, null)}"

            ToneMappingMode.NONE -> (if (hardwareDecode) "" else "format=nv12,hwupload,") + scaleVaapi(size, "nv12")
        }
        val video = "[0:${videoStream.index}]$filters,$PAD_VIDEO"

        return if (subtitleInput != null) {
            val subtitleScale = size?.let { ",${scaleVaapi(it, null)}" }.orEmpty()
            "$video[base];${subtitleInput}format=bgra,hwupload$subtitleScale[sub];" +
                    "[base][sub]overlay_vaapi=eof_action=pass:repeatlast=0[vout]"
        } else {
            "$video[vout]"
        }
    }

    /**
     * The encoder follows the pipeline, software encoding takes a CRF and a preset, VAAPI a constant QP.
     */
    private fun videoEncoderArgs(acceleration: HardwareAcceleration): List<String> = buildList {
        val quality = videoConfiguration.quality.toString()
        addAll(listOf("-c:v", acceleration.encoder))
        when (acceleration) {
            HardwareAcceleration.NONE ->
                addAll(listOf("-preset", videoConfiguration.softwarePreset.ffmpegName, "-crf", quality))

            HardwareAcceleration.VAAPI -> addAll(listOf("-qp", quality))
        }
        addAll(listOf("-profile:v", "high"))
        addAll(videoConfiguration.extraEncoderArgs)
    }

    fun toneMapping(videoStream: MediaItemStream): ToneMappingMode {
        val mode = videoConfiguration.toneMappingMode
        val vaapi = videoConfiguration.hardwareAcceleration == HardwareAcceleration.VAAPI
        return when {
            videoStream.videoRange != VideoRange.HDR -> ToneMappingMode.NONE
            mode == ToneMappingMode.VAAPI && !vaapi -> ToneMappingMode.NONE
            else -> mode
        }
    }

    private fun libplacebo(size: Pair<Int, Int>?, format: String): String = listOfNotNull(
        "libplacebo=tonemapping=${videoConfiguration.toneMappingAlgorithm}",
        size?.let { [width, height] -> "w=$width:h=$height" },
        "colorspace=bt709:color_primaries=bt709:color_trc=bt709:range=tv:format=$format",
    ).joinToString(":")

    private fun scaleVaapi(size: Pair<Int, Int>?, format: String?): String = listOfNotNull(
        size?.let { [width, height] -> "w=$width:h=$height" },
        format?.let { "format=$it" },
    ).joinToString(":").let { if (it.isEmpty()) "scale_vaapi" else "scale_vaapi=$it" }

    fun canDecodeInHardware(videoStream: MediaItemStream): Boolean {
        val bitDepth = videoStream.bitDepth ?: 8
        val yuv420 = videoStream.pixelFormat?.let { "422" in it || "444" in it } != true
        return videoStream.codec in videoConfiguration.hardwareDecodeCodecs && yuv420 &&
                bitDepth <= if (videoStream.codec == "h264") 8 else 10
    }

    fun outputSize(videoStream: MediaItemStream): Pair<Int, Int>? {
        val width = videoStream.width ?: return null
        val height = videoStream.height ?: return null
        val maxHeight = videoConfiguration.maxHeight
        return if (height > maxHeight) {
            (width * maxHeight / height / 2 * 2) to maxHeight
        } else {
            width to height
        }
    }

    /**
     * With stream copy ffmpeg seeks to the keyframe before `-ss`, and for streams with B-frames it seeks
     * ~0.13s earlier still. Seeking slightly past the segment start keyframe (but before the next one)
     * makes it land exactly on the segment start.
     */
    private fun copySeekOffset(start: Double, keyframes: List<Double>?): Double {
        val gap = keyframes?.firstOrNull { it > start + KEYFRAME_EPSILON }?.let { it - start }
        return if (gap == null || gap > COPY_SEEK_OFFSET * 1.5) COPY_SEEK_OFFSET else gap / 2
    }

    private fun format(seconds: Double) = String.format(Locale.ROOT, "%.6f", seconds)

    companion object {

        const val SEGMENT_LIST = "segments.csv"
        private const val COPY_SEEK_OFFSET = 0.2
        private const val KEYFRAME_EPSILON = 0.001
        private const val PAD_VIDEO = "tpad=stop_mode=clone:stop=-1"
    }
}
