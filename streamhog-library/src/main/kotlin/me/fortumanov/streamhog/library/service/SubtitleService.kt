package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaStreamType
import org.springframework.stereotype.Service
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.extension
import kotlin.io.path.nameWithoutExtension

@Service
class SubtitleService(
    private val nameParser: NameParser,
    private val ffmpegService: FfMpegService,
) {

    fun getSubtitleText(stream: MediaItemStream): String? {
        val text = if (stream.external) {
            stream.path?.let { ffmpegService.convertSubtitle(Path.of(it)) }
        } else {
            // TODO cache extracted subtitles
            ffmpegService.extractSubtitles(Path.of(stream.mediaItem.path), stream.index)
        }

        return text?.let { setVttLinePosition(it, "-3") }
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
        else -> path.extension
    }

    private fun setVttLinePosition(vtt: String, line: String): String =
        vtt.lineSequence().joinToString("\n") { l ->
            if ("-->" in l) "${l.trimEnd()} line:$line" else l
        }
}
