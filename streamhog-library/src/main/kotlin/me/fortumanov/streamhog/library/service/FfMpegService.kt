package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.nio.file.Path
import kotlin.io.path.absolutePathString

@Service
class FfMpegService(
    private val processRunner: ProcessRunner,
    @Value($$"${ffmpeg.path}") val ffMpegPath: String,
) {

    val logger = loggerFor<FfMpegService>()

    fun extractSubtitles(mediaPath: Path, index: Int): String? {
        val result = processRunner.run(
            listOf(
                ffMpegPath,
                "-i", mediaPath.absolutePathString(),
                "-map", "0:$index",
                "-f", "webvtt",
                "-"
            )
        )

        return if (result.exitCode == 0) {
            result.stdout
        } else {
            logger.error("Failed extracting subtitles from [{}:{}] with error [{}]", mediaPath, index, result.stderr)
            null
        }
    }

    fun convertSubtitle(path: Path): String? {
        val result = processRunner.run(
            listOf(
                ffMpegPath,
                "-i", path.absolutePathString(),
                "-f", "webvtt",
                "-"
            )
        )

        return if (result.exitCode == 0) {
            result.stdout
        } else {
            logger.error("Failed converting subtitles from [{}] with error [{}]", path, result.stderr)
            null
        }
    }
}