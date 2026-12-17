package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.MediaItemStream
import org.springframework.stereotype.Service
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.readLines
import kotlin.io.path.writeLines

@Service
class KeyframeService(
    private val transcodingConfiguration: TranscodingConfiguration,
) {

    private val logger = loggerFor<KeyframeService>()

    fun hasCachedKeyframes(mediaItemId: Long): Boolean = cacheFile(mediaItemId).exists()

    fun evictKeyframes(mediaItemId: Long) {
        cacheFile(mediaItemId).deleteIfExists()
    }

    fun findKeyframes(videoStream: MediaItemStream, timeout: Duration): List<Double>? {
        val cacheFile = cacheFile(videoStream.mediaItem.id)
        if (cacheFile.exists()) {
            return cacheFile.readLines().mapNotNull { it.toDoubleOrNull() }
        }

        return extractKeyframes(videoStream, timeout)?.also { keyframes ->
            cacheFile.createParentDirectories()
            cacheFile.writeLines(keyframes.map { it.toString() })
        }
    }

    private fun cacheFile(mediaItemId: Long): Path =
        transcodingConfiguration.cacheDirectory.resolve("keyframes").resolve("$mediaItemId.txt")

    private fun extractKeyframes(videoStream: MediaItemStream, timeout: Duration): List<Double>? {
        val process = ProcessBuilder(
            transcodingConfiguration.ffprobePath,
            "-v", "error",
            "-select_streams", "${videoStream.index}",
            "-show_entries", "packet=pts_time,flags",
            "-of", "csv=p=0",
            videoStream.mediaItem.path,
        ).redirectError(ProcessBuilder.Redirect.DISCARD).start()

        val keyframes = mutableListOf<Double>()
        val reader = Thread.ofVirtual().start {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val parts = line.split(",")
                    if (parts.size >= 2 && parts[1].startsWith("K")) {
                        parts[0].toDoubleOrNull()?.let(keyframes::add)
                    }
                }
            }
        }

        val finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)
        if (!finished) {
            process.destroyForcibly()
            logger.warn("Keyframe extraction for [{}] timed out", videoStream.mediaItem.path)
            return null
        }
        reader.join()

        return if (process.exitValue() == 0 && keyframes.isNotEmpty()) {
            keyframes.sorted()
        } else {
            logger.warn(
                "Keyframe extraction for [{}] failed with exit code [{}]",
                videoStream.mediaItem.path,
                process.exitValue()
            )
            null
        }
    }
}
