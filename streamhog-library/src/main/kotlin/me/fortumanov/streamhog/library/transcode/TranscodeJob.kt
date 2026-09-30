package me.fortumanov.streamhog.library.transcode

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.playback.TranscodeProgress
import me.fortumanov.streamhog.library.service.FfMpegCommandBuilder
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.io.path.exists
import kotlin.io.path.readLines

class TranscodeJob(
    val startSegment: Int,
    val startSeconds: Double,
    val directory: Path,
    command: List<String>,
) {

    private val logger = loggerFor<TranscodeJob>()
    private val process: Process = ProcessBuilder(command).start()
    private val progress = AtomicReference<TranscodeProgress?>()
    private val errorLines = ArrayDeque<String>()

    init {
        logger.info("Started ffmpeg [{}] at segment [{}]: {}", process.pid(), startSegment, command.joinToString(" "))

        Thread.ofVirtual().name("ffmpeg-progress-${process.pid()}").start {
            val parser = ProgressParser()
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line -> parser.parse(line)?.let(progress::set) }
            }
        }
        Thread.ofVirtual().name("ffmpeg-stderr-${process.pid()}").start {
            process.errorStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    synchronized(errorLines) {
                        errorLines.addLast(line)
                        if (errorLines.size > MAX_ERROR_LINES) errorLines.removeFirst()
                    }
                }
            }
        }
        process.onExit().thenAccept {
            val exitCode = it.exitValue()
            if (exitCode == 0) {
                logger.info("ffmpeg [{}] finished", it.pid())
            } else {
                logger.warn("ffmpeg [{}] exited with [{}]: {}", it.pid(), exitCode, errors().joinToString("\n"))
            }
        }
    }

    val running: Boolean get() = process.isAlive

    val exitCode: Int? get() = if (process.isAlive) null else process.exitValue()

    fun progress(): TranscodeProgress? = progress.get()

    fun positionSeconds(): Double = startSeconds + (progress()?.outTimeMillis ?: 0) / 1000.0

    fun speed(): Double? = progress()?.speed?.takeIf { it > 0 }

    fun errors(): List<String> = synchronized(errorLines) { errorLines.toList() }

    fun completedSegments(): Set<Int> {
        val list = directory.resolve(FfMpegCommandBuilder.SEGMENT_LIST)
        return if (list.exists()) {
            list.readLines().mapNotNull { it.substringBefore(".ts").toIntOrNull() }.toSet()
        } else {
            emptySet()
        }
    }

    fun stop() {
        if (process.isAlive) {
            process.destroy()
            if (!process.waitFor(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly()
            }
        }
    }

    companion object {

        private const val MAX_ERROR_LINES = 50
        private const val STOP_TIMEOUT_SECONDS = 5L
    }
}
