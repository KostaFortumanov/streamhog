package me.fortumanov.streamhog.library.transcode

import me.fortumanov.streamhog.library.domain.playback.PlaybackDecision
import me.fortumanov.streamhog.library.domain.playback.SegmentPlan
import java.nio.file.Path
import java.time.Instant
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class TranscodeSession(
    val id: UUID,
    val userId: Long,
    val decision: PlaybackDecision,
    val plan: SegmentPlan,
    val keyframes: List<Double>?,
    val directory: Path,
) {

    @Volatile
    var job: TranscodeJob? = null

    @Volatile
    var lastAccess: Instant = Instant.now()

    @Volatile
    var closed = false

    private var jobCount = 0
    private val segmentRequests = AtomicLong()

    val segments = ConcurrentHashMap<Int, Path>()

    val playlist: Path get() = directory.resolve(PLAYLIST)

    fun nextJobDirectory(): Path = directory.resolve("job-${jobCount++}")

    fun nextSegmentRequest(): Long = segmentRequests.incrementAndGet()

    fun isLatestSegmentRequest(request: Long): Boolean = segmentRequests.get() == request

    fun touch() {
        lastAccess = Instant.now()
    }

    fun collectCompletedSegments() {
        job?.let { job ->
            job.completedSegments().forEach { segment ->
                segments.putIfAbsent(segment, job.directory.resolve("$segment.ts"))
            }
        }
    }

    companion object {

        const val PLAYLIST = "playlist.m3u8"
    }
}
