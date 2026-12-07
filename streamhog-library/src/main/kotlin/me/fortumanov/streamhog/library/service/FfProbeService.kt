package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.getIfNotBlank
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.VideoRange
import me.fortumanov.streamhog.library.domain.VideoRangeType
import me.fortumanov.streamhog.library.domain.ffprobe.*
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue
import java.nio.file.Path
import java.time.LocalTime
import kotlin.io.path.absolutePathString
import kotlin.io.path.fileSize
import kotlin.time.Duration.Companion.seconds

@Service
class FfProbeService(
    private val processRunner: ProcessRunner,
    private val objectMapper: ObjectMapper,
    private val transcodingConfiguration: TranscodingConfiguration,
    private val libraryConfiguration: LibraryConfiguration,
) {

    fun probeFile(filePath: Path): MediaInfo? {
        val command = buildFfProbeCommand(filePath)
        val result = processRunner.run(command)

        return if (result.exitCode == 0) {
            val output = objectMapper.readValue<FfProbeOutput>(result.stdout)
            val streams = mapStreams(output.streams, output.format)
            val containerBitRate = output.format.bitrate?.toLongOrNull()
            val videoStreamBitReate = streams.firstOrNull { it.type == MediaStreamType.VIDEO }?.bitrate
            val totalBitrate = if (containerBitRate == videoStreamBitReate) {
                streams.sumOf { it.bitrate ?: 0 }
            } else {
                containerBitRate ?: 0
            }
            val durationMillis = secondsToMillis(output.format.duration)
                ?: output.streams.mapNotNull { secondsToMillis(it.duration) }.maxOrNull()
                ?: 0L

            MediaInfo(
                container = mapContainer(output.format.formatName, filePath),
                durationMillis = durationMillis,
                sizeBytes = output.format.size?.toLongOrNull() ?: filePath.fileSize(),
                totalBitrate = totalBitrate,
                streams = streams,
                chapters = mapChapters(output.chapters, durationMillis),
                // TODO attachments(images, fonts, etc...)
            )
        } else {
            null
        }
    }

    fun mapContainer(formatName: String, filePath: Path): String =
        containerFromExtension(filePath)?.takeIf { it in formatName.split(",") } ?: formatName

    fun mapStreams(streams: List<FfProbeStream>, format: FfProbeFormat): List<MediaStream> =
        streams.mapNotNull { stream ->
            val type = when (stream.codecType) {
                "audio" -> MediaStreamType.AUDIO

                "subtitle" -> MediaStreamType.SUBTITLE

                "video" if (stream.codecName !in listOf("mjpeg", "bmp", "gif", "png", "webp")) -> MediaStreamType.VIDEO

                else -> return@mapNotNull null
            }
            val aspectRatio = simplifyAspectRatio(stream.displayAspectRatio)
            val [videoRange, videoRangeType] = videoRangeAndType(stream, type)

            val bitRate = if (type == MediaStreamType.VIDEO || type == MediaStreamType.AUDIO) {
                // TODO estimate bitrate
                stream.bitRate?.toLongOrNull() ?: parseBitRateFromTags(stream) ?: format.bitrate?.toLongOrNull()
            } else {
                null
            }

            MediaStream(
                index = stream.index,
                type = type,
                profile = stream.profile,
                codec = stream.codecName ?: return@mapNotNull null,
                level = stream.level,
                codecTag = stream.codecTagString.takeIf { !it.contains("[0]") },
                width = stream.width,
                height = stream.height,
                aspectRatio = aspectRatio,
                anamorphic = isAnamorphic(stream, aspectRatio),
                interlaced = stream.interlaced,
                averageFrameRate = parseFrameRate(stream.averageFrameRate),
                realFrameRate = parseFrameRate(stream.realFrameRate),
                bitrate = bitRate,
                bitDepth = bitDepth(stream),
                videoRange = videoRange,
                videoRangeType = videoRangeType,
                colorSpace = stream.colorSpace,
                colorTransfer = stream.colorTransfer,
                colorPrimaries = stream.colorPrimaries,
                pixelFormat = stream.pixelFormat,
                sampleRate = stream.sampleRate,
                channels = stream.channels,
                channelLayout = stream.channelLayout,
                default = stream.default,
                forced = stream.forced,
                hearingImpaired = stream.hearingImpaired,
                language = stream.tags.getIfNotBlank("language"),
                title = streamTitle(stream, type),
            )
        }

    fun mapChapters(chapters: List<FfProbeChapter>, durationMillis: Long): List<MediaChapter> =
        chapters.mapNotNull { chapter ->
            val startMillis = secondsToMillis(chapter.startTime)
            if (startMillis != null && startMillis in (0..durationMillis)) {
                MediaChapter(
                    title = chapter.tags.getIfNotBlank("title") ?: "",
                    startMillis = startMillis,
                )
            } else {
                null
            }
        }.mapIndexed { index, chapter ->
            chapter.copy(title = chapter.title.ifBlank { "Chapter ${index + 1}" })
        }

    fun videoRangeAndType(
        stream: FfProbeStream,
        mediaStreamType: MediaStreamType,
    ): Pair<VideoRange?, VideoRangeType?> = if (mediaStreamType == MediaStreamType.VIDEO) {
        // TODO HDR10+ and Dolby vision
        when (stream.colorTransfer) {
            "smpte2084" -> VideoRange.HDR to VideoRangeType.HDR10
            "arib-std-b67" -> VideoRange.HDR to VideoRangeType.HLG
            else -> VideoRange.SDR to VideoRangeType.SDR
        }
    } else {
        null to null
    }

    fun bitDepth(stream: FfProbeStream): Int? = when {
        stream.bitsPerSample != null && stream.bitsPerSample != 0 -> stream.bitsPerSample
        stream.bitsPerRawSample?.toIntOrNull() != null && stream.bitsPerRawSample != "0" -> stream.bitsPerRawSample.toInt()
        stream.pixelFormat == "yuv420p" || stream.pixelFormat == "yuv444p" -> 8
        stream.pixelFormat == "yuv420p10le" || stream.pixelFormat == "yuv444p10le" -> 10
        stream.pixelFormat == "yuv420p12le" || stream.pixelFormat == "yuv444p12le" -> 12
        else -> null
    }

    fun isAnamorphic(stream: FfProbeStream, aspectRatio: String?): Boolean = with(stream) {
        when {
            displayAspectRatio.isNullOrBlank() && sampleAspectRatio.isNullOrBlank() -> false
            sampleAspectRatio == "1:1" -> false
            sampleAspectRatio != "0:1" -> true
            displayAspectRatio == "0:1" -> false
            aspectRatio != null && aspectRatio == simplifyAspectRatio(stream.width, stream.height) -> true
            else -> false
        }
    }

    fun buildFfProbeCommand(filePath: Path): List<String> = buildList {
        add(transcodingConfiguration.ffprobePath)
        libraryConfiguration.ffprobeProbeSize?.let {
            addAll(listOf("-probesize", it))
        }
        libraryConfiguration.ffprobeAnalyzeDuration?.let {
            addAll(listOf("-analyzeduration", it))
        }
        addAll(commonArguments(filePath))
    }

    private fun commonArguments(filePath: Path): List<String> = listOf(
        "-i", filePath.absolutePathString(),
        "-threads", Runtime.getRuntime().availableProcessors().toString(),
        "-v", "warning",
        "-print_format", "json",
        "-show_streams",
        "-show_format",
        "-show_chapters",
    )

    fun simplifyAspectRatio(aspectRatio: String?): String? =
        aspectRatio?.split(":")?.mapNotNull { it.toIntOrNull() }?.let {
            simplifyAspectRatio(it.getOrNull(0), it.getOrNull(1))
        }

    fun simplifyAspectRatio(width: Int?, height: Int?): String? = if (width != null && height != null) {
        tailrec fun gcd(x: Int, y: Int): Int = if (y == 0) x else gcd(y, x % y)

        val denominator = gcd(width, height)
        "${width / denominator}:${height / denominator}"
    } else {
        null
    }

    fun streamTitle(stream: FfProbeStream, mediaStreamType: MediaStreamType): String? =
        stream.tags.getIfNotBlank("title")
            ?: stream.tags.getIfNotBlank("handler_name")
                ?.takeIf { mediaStreamType == MediaStreamType.SUBTITLE && it != "SubtitleHandler" }

    fun parseFrameRate(frameRate: String?): Float? = frameRate?.let { frameRate ->
        val parts = frameRate.split("/").mapNotNull { it.toFloatOrNull() }

        if (parts.size == 2 && parts[1] != 0f) {
            val [dividend, divisor] = parts
            dividend / divisor
        } else {
            null
        }
    }

    fun parseBitRateFromTags(stream: FfProbeStream): Long? {
        val bps = (stream.tags.getIfNotBlank("BPS-eng") ?: stream.tags.getIfNotBlank("BPS"))?.toLongOrNull()
        return bps ?: run {
            val numBytes = (stream.tags.getIfNotBlank("NUMBER_OF_BYTES-eng")
                ?: stream.tags.getIfNotBlank("NUMBER_OF_BYTES"))?.toLongOrNull()
            val duration = (stream.tags.getIfNotBlank("DURATION-eng") ?: stream.tags.getIfNotBlank("DURATION"))?.let {
                LocalTime.parse(it).toSecondOfDay()
            }

            if (numBytes != null && duration != null && duration != 0) {
                (numBytes * 8) / duration
            } else {
                null
            }
        }
    }

    fun secondsToMillis(seconds: String?): Long? = seconds?.toDoubleOrNull()?.seconds?.inWholeMilliseconds
}
