package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.configuration.TranscodingProperties
import me.fortumanov.streamhog.library.domain.MediaItemStream
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.concurrent.TimeUnit
import kotlin.io.path.*

@Service
class KeyframeService(
    private val properties: TranscodingProperties,
    @Value($$"${ffprobe.path}") private val ffProbePath: String,
) {

    private val logger = loggerFor<KeyframeService>()

    fun findKeyframes(videoStream: MediaItemStream): List<Double>? {
        val cacheFile = properties.directory.resolve("keyframes").resolve("${videoStream.mediaItem.id}.txt")
        if (cacheFile.exists()) {
            return cacheFile.readLines().mapNotNull { it.toDoubleOrNull() }
        }

        return extractKeyframes(videoStream)?.also { keyframes ->
            cacheFile.createParentDirectories()
            cacheFile.writeLines(keyframes.map { it.toString() })
        }
    }

    private fun extractKeyframes(videoStream: MediaItemStream): List<Double>? {
        val process = ProcessBuilder(
            ffProbePath,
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

        val finished = process.waitFor(properties.keyframeTimeout.toMillis(), TimeUnit.MILLISECONDS)
        if (!finished) {
            process.destroyForcibly()
            logger.warn("Keyframe extraction for [{}] timed out", videoStream.mediaItem.path)
            return null
        }
        reader.join()

        return if (process.exitValue() == 0 && keyframes.isNotEmpty()) {
            keyframes.sorted()
        } else {
            logger.warn("Keyframe extraction for [{}] failed with exit code [{}]", videoStream.mediaItem.path, process.exitValue())
            null
        }
    }
}
