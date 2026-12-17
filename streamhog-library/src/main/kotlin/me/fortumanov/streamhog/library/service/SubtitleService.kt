package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaStreamType
import org.springframework.stereotype.Service
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.*

@Service
class SubtitleService(
    private val nameParser: NameParser,
    private val ffmpegService: FfMpegService,
    private val transcodingConfiguration: TranscodingConfiguration,
) {

    fun getSubtitleText(stream: MediaItemStream): String? {
        val text = if (stream.external) {
            stream.path?.let { ffmpegService.convertSubtitle(Path.of(it)) }
        } else {
            extractSubtitles(stream)
        }

        return text?.let { setVttLinePosition(it, "-3") }
    }

    fun evictExtractedSubtitles(streamIds: Collection<Long>) {
        streamIds.forEach { extractedSubtitleFile(it).deleteIfExists() }
    }

    private fun extractedSubtitleFile(streamId: Long): Path =
        transcodingConfiguration.cacheDirectory.resolve("subtitles").resolve("$streamId.vtt")

    private fun extractSubtitles(stream: MediaItemStream): String? {
        val cacheFile = extractedSubtitleFile(stream.id)
        if (cacheFile.exists()) {
            return cacheFile.readText()
        }

        return ffmpegService.extractSubtitles(Path.of(stream.mediaItem.path), stream.index)?.also { text ->
            cacheFile.createParentDirectories()
            val tempFile = createTempFile(cacheFile.parent, "${stream.id}-", ".tmp")
            tempFile.writeText(text)
            tempFile.moveTo(cacheFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
    }

    fun matchSubtitles(videoFiles: List<Path>, subtitlesFiles: List<Path>): Map<Path, List<Path>> {
        val videoPathsByDirectory = videoFiles.groupBy { it.parent }

        return subtitlesFiles.mapNotNull { subtitle ->
            val matchedVideo = videoPathsByDirectory[subtitle.parent].orEmpty().filter {
                val videoName = it.nameWithoutExtension
                val subtitleName = subtitle.nameWithoutExtension

                videoName == subtitleName ||
                        (subtitleName.startsWith(videoName) && subtitleName.getOrNull(videoName.length) == '.')
            }.maxByOrNull { it.nameWithoutExtension.length }

            matchedVideo?.let { it to subtitle }
        }.groupBy({ it.first }, { it.second })
    }

    fun parseExternalSubtitle(subtitlePath: Path, index: Int, mediaItem: MediaItem): MediaItemStream {
        val parsed = nameParser.parseSubtitle(subtitlePath, Path.of(mediaItem.path))
        return MediaItemStream(
            id = 0L,
            index = index,
            codec = subtitleExtensionToCodec(subtitlePath),
            type = MediaStreamType.SUBTITLE,
            mediaItem = mediaItem,
            default = parsed.default,
            forced = parsed.forced,
            hearingImpaired = parsed.hearingImpaired,
            language = parsed.language,
            title = parsed.title,
            external = true,
            path = subtitlePath.absolutePathString(),
        )
    }

    private fun subtitleExtensionToCodec(path: Path): String = when (path.extension) {
        "srt" -> "subrip"
        "vtt" -> "webvtt"
        "ssa" -> "ass"
        else -> path.extension
    }

    private fun setVttLinePosition(vtt: String, line: String): String =
        vtt.lineSequence().joinToString("\n") { l ->
            if ("-->" in l) "${l.trimEnd()} line:$line" else l
        }
}
