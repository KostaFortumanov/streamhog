package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import org.springframework.stereotype.Service
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.fileSize
import kotlin.io.path.isRegularFile

@Service
class FfMpegService(
    private val processRunner: ProcessRunner,
    private val transcodingConfiguration: TranscodingConfiguration,
) {

    val logger = loggerFor<FfMpegService>()

    fun extractSubtitles(mediaPath: Path, index: Int): String? {
        val (stdout, stderr, exitCode) = processRunner.run(
            listOf(
                transcodingConfiguration.ffmpegPath,
                "-i", mediaPath.absolutePathString(),
                "-map", "0:$index",
                "-f", "webvtt",
                "-"
            )
        )

        return if (exitCode == 0) {
            stdout
        } else {
            logger.error("Failed extracting subtitles from [{}:{}] with error [{}]", mediaPath, index, stderr)
            null
        }
    }

    fun extractFrame(mediaPath: Path, positionMillis: Long, destination: Path): Boolean {
        val maxWidth = 1280
        val comparedFrames = 50
        val filter =
            "scale=w='trunc(min($maxWidth,iw*sar)/2)*2':h='trunc(ow/dar/2)*2',setsar=1,thumbnail=$comparedFrames"

        val (stderr, exitCode) = processRunner.run(
            listOf(
                transcodingConfiguration.ffmpegPath,
                "-hide_banner", "-nostats", "-nostdin", "-loglevel", "fatal",
                "-ss", "${positionMillis}ms",
                "-i", mediaPath.absolutePathString(),
                "-map", "0:V:0",
                "-vf", filter,
                "-frames:v", "1",
                "-c:v", "mjpeg",
                "-q:v", "3",
                "-f", "image2",
                "-update", "1",
                "-y", destination.absolutePathString(),
            )
        )

        val extracted = exitCode == 0 && destination.isRegularFile() && destination.fileSize() > 0
        if (!extracted) {
            logger.error("Failed extracting frame from [{}] with error [{}]", mediaPath, stderr)
        }
        return extracted
    }

    fun convertSubtitle(path: Path): String? {
        val (stdout, stderr, exitCode) = processRunner.run(
            listOf(
                transcodingConfiguration.ffmpegPath,
                "-i", path.absolutePathString(),
                "-f", "webvtt",
                "-"
            )
        )

        return if (exitCode == 0) {
            stdout
        } else {
            logger.error("Failed converting subtitles from [{}] with error [{}]", path, stderr)
            null
        }
    }
}
