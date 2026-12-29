package me.fortumanov.streamhog.library.service

import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.playback.PlaybackDecision
import me.fortumanov.streamhog.library.domain.playback.StreamAction
import me.fortumanov.streamhog.library.transcode.*
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.nio.file.Path
import java.time.Instant
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText

@Service
class TranscodeSessionService(
    private val transcodingConfiguration: TranscodingConfiguration,
    private val keyframeService: KeyframeService,
    private val playlistService: HlsPlaylistService,
    private val commandBuilder: FfMpegCommandBuilder,
) {

    private val logger = loggerFor<TranscodeSessionService>()
    private val sessions = ConcurrentHashMap<UUID, TranscodeSession>()
    private val sessionsDirectory: Path get() = transcodingConfiguration.directory.resolve("sessions")

    @PostConstruct
    fun cleanUpLeftovers() {
        sessionsDirectory.toFile().deleteRecursively()
    }

    @PreDestroy
    fun stopAll() {
        sessions.keys.forEach(::remove)
    }

    fun create(decision: PlaybackDecision, userId: Long, startPositionMillis: Long): TranscodeSession {
        sessions.values
            .filter { it.userId == userId && it.decision.mediaItem.id == decision.mediaItem.id }
            .forEach { remove(it.id) }

        val keyframes = if (decision.videoAction == StreamAction.COPY) {
            keyframeService.findKeyframes(decision.videoStream, transcodingConfiguration.keyframeTimeout)
        } else {
            null
        }
        val effectiveDecision = if (decision.videoAction == StreamAction.COPY && keyframes == null) {
            decision.copy(videoAction = StreamAction.TRANSCODE)
        } else {
            decision
        }
        val plan = if (keyframes != null) {
            playlistService.keyframeSegments(keyframes, decision.mediaItem.durationMillis)
        } else {
            playlistService.fixedSegments(decision.mediaItem.durationMillis)
        }

        val id = UUID.randomUUID()
        val directory = sessionsDirectory.resolve(id.toString()).createDirectories()
        val session = TranscodeSession(id, userId, effectiveDecision, plan, keyframes, directory)
        session.playlist.writeText(playlistService.playlist(plan))
        sessions[id] = session

        try {
            synchronized(session) {
                startJob(session, plan.segmentAt(startPositionMillis / 1000.0))
            }
        } catch (e: Exception) {
            remove(id)
            throw e
        }
        return session
    }

    fun find(sessionId: UUID, userId: Long): TranscodeSession? =
        sessions[sessionId]?.takeIf { it.userId == userId }?.also { it.touch() }

    /** Unlike [find], this doesn't count as an access that keeps the session from being removed when idle. */
    fun peek(sessionId: UUID): TranscodeSession? = sessions[sessionId]

    fun hasRunningJobs(): Boolean = sessions.values.any { it.job?.running == true }

    fun segment(session: TranscodeSession, segment: Int): Path {
        require(segment in 0 until session.plan.count) { "Segment [$segment] out of range" }

        val request = session.nextSegmentRequest()
        val deadline = Instant.now().plus(transcodingConfiguration.segmentTimeout)
        while (true) {
            session.collectCompletedSegments()
            session.segments[segment]?.let { return it }

            synchronized(session) {
                if (session.closed) {
                    throw TranscodeSessionClosedException("Transcode session [${session.id}] is closed")
                }
                val job = session.job
                if (job == null || !willReachSoon(session, job, segment)) {
                    session.collectCompletedSegments()
                    session.segments[segment]?.let { return it }
                    if (!session.isLatestSegmentRequest(request)) {
                        throw SegmentRequestSupersededException("Request for segment [$segment] superseded")
                    }
                    if (job != null && job.exitCode.let { it != null && it != 0 } && job.startSegment == segment) {
                        throw TranscodeFailedException(
                            "Transcoding segment [$segment] failed: ${
                                job.errors().lastOrNull()
                            }"
                        )
                    }
                    startJob(session, segment)
                }
            }

            if (Instant.now().isAfter(deadline)) {
                throw TranscodeFailedException("Timed out waiting for segment [$segment]")
            }
            session.touch()
            Thread.sleep(SEGMENT_POLL_MILLIS)
        }
    }

    fun remove(sessionId: UUID) {
        sessions.remove(sessionId)?.let { session ->
            synchronized(session) {
                session.closed = true
                session.job?.stop()
                session.job = null
            }
            session.directory.toFile().deleteRecursively()
            logger.info("Removed transcode session [{}]", sessionId)
        }
    }

    @Scheduled(fixedDelay = 30_000)
    fun removeIdleSessions() {
        val idleSince = Instant.now().minus(transcodingConfiguration.idleTimeout)
        sessions.values.filter { it.lastAccess.isBefore(idleSince) }.forEach { remove(it.id) }
    }

    private fun willReachSoon(session: TranscodeSession, job: TranscodeJob, segment: Int): Boolean {
        if (!job.running || segment < job.startSegment) {
            return false
        }
        val secondsAhead = session.plan.start(segment) - job.positionSeconds()
        val speed = maxOf(job.speed() ?: 1.0, 1.0)
        return secondsAhead / speed <= transcodingConfiguration.restartThreshold.toSeconds()
    }

    private fun startJob(session: TranscodeSession, segment: Int) {
        check(!session.closed) { "Transcode session [${session.id}] is closed" }
        session.job?.stop()
        val runningJobs = sessions.values.count { it.id != session.id && it.job?.running == true }
        if (runningJobs >= transcodingConfiguration.maxConcurrentJobs) {
            throw TranscodeLimitExceededException("Maximum of [${transcodingConfiguration.maxConcurrentJobs}] transcodes reached")
        }

        val directory = session.nextJobDirectory().createDirectories()
        val command = commandBuilder.build(session.decision, session.plan, segment, directory, session.keyframes)
        session.job = TranscodeJob(segment, session.plan.start(segment), directory, command)
    }

    companion object {

        private const val SEGMENT_POLL_MILLIS = 100L
    }
}
