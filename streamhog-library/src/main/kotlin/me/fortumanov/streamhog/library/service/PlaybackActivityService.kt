package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.service.PlaybackConfiguration
import me.fortumanov.streamhog.library.domain.api.PlaybackResponse
import me.fortumanov.streamhog.library.domain.playback.ActivePlayback
import me.fortumanov.streamhog.library.domain.playback.ActivePlaybackKey
import me.fortumanov.streamhog.library.domain.playback.PlaybackState
import me.fortumanov.streamhog.library.event.MediaWatchedEvent
import me.fortumanov.streamhog.library.event.PlaybackActivityChangedEvent
import me.fortumanov.streamhog.security.domain.StreamhogSession
import org.springframework.context.ApplicationEventPublisher
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

@Service
class PlaybackActivityService(
    private val playbackConfiguration: PlaybackConfiguration,
    private val eventPublisher: ApplicationEventPublisher,
) {

    private val missedReports = 3L
    private val minPlayingTimeout = Duration.ofMinutes(1)
    private val pausedTimeout = Duration.ofMinutes(30)

    private val active = ConcurrentHashMap<ActivePlaybackKey, ActivePlayback>()

    fun findActive(): List<ActivePlayback> = active.values.sortedWith(
        compareBy({ it.username }, { it.key.sessionId }, { it.key.mediaItemId }),
    )

    fun started(
        session: StreamhogSession,
        mediaItemId: Long,
        positionMillis: Long,
        subtitleStreamId: Long?,
        playback: PlaybackResponse,
    ) {
        val key = ActivePlaybackKey(session.id, mediaItemId)
        // autoplay moves on to the next item without stopping the previous one
        active.keys.removeIf { it.sessionId == session.id && it != key }
        var previous: ActivePlayback? = null
        active.compute(key) { _, existing ->
            previous = existing
            activePlayback(
                key = key,
                session = session,
                state = PlaybackState.PLAYING,
                positionMillis = positionMillis,
                audioStreamId = playback.audioStreamId,
                subtitleStreamId = subtitleStreamId,
                playback = playback,
                existing = existing,
            )
        }
        eventPublisher.publishEvent(PlaybackActivityChangedEvent)
        publishWatched(previous, session, positionMillis)
    }

    fun progressed(
        session: StreamhogSession,
        mediaItemId: Long,
        positionMillis: Long,
        audioStreamId: Long?,
        subtitleStreamId: Long?,
        state: PlaybackState,
    ) {
        val key = ActivePlaybackKey(session.id, mediaItemId)
        var previous: ActivePlayback? = null
        if (state == PlaybackState.STOPPED) {
            previous = active.remove(key)
        } else {
            active.compute(key) { _, existing ->
                previous = existing
                activePlayback(
                    key = key,
                    session = session,
                    state = state,
                    positionMillis = positionMillis,
                    audioStreamId = audioStreamId ?: existing?.audioStreamId,
                    subtitleStreamId = subtitleStreamId,
                    playback = existing?.playback,
                    existing = existing,
                )
            }
        }
        eventPublisher.publishEvent(PlaybackActivityChangedEvent)
        publishWatched(previous, session, positionMillis)
    }

    fun removeSession(sessionId: Long): List<ActivePlayback> {
        val removed = active.keys.filter { it.sessionId == sessionId }.mapNotNull(active::remove)
        if (removed.isNotEmpty()) {
            eventPublisher.publishEvent(PlaybackActivityChangedEvent)
        }
        return removed
    }

    private fun publishWatched(previous: ActivePlayback?, session: StreamhogSession, positionMillis: Long) {
        val watchedMillis = previous?.watchedMillis(positionMillis, Instant.now()) ?: 0
        if (previous != null && watchedMillis > 0) {
            eventPublisher.publishEvent(MediaWatchedEvent(session.user.id, previous.key.mediaItemId, watchedMillis))
        }
    }

    @Scheduled(fixedDelay = 15_000)
    fun removeStale() = removeStale(Instant.now())

    fun removeStale(now: Instant) {
        val removed = active.values.removeIf { it.updatedAt.plus(timeout(it.state)).isBefore(now) }
        if (removed) {
            eventPublisher.publishEvent(PlaybackActivityChangedEvent)
        }
    }

    /** Clients that disappear without reporting a stop are dropped after this long. Paused players don't report progress. */
    private fun timeout(state: PlaybackState): Duration =
        if (state == PlaybackState.PAUSED) {
            pausedTimeout
        } else {
            maxOf(
                minPlayingTimeout,
                Duration.ofSeconds(playbackConfiguration.progressReportIntervalSeconds * missedReports),
            )
        }

    private fun activePlayback(
        key: ActivePlaybackKey,
        session: StreamhogSession,
        state: PlaybackState,
        positionMillis: Long,
        audioStreamId: Long?,
        subtitleStreamId: Long?,
        playback: PlaybackResponse?,
        existing: ActivePlayback?,
    ) = ActivePlayback(
        key = key,
        username = session.user.username,
        deviceName = session.deviceName,
        state = state,
        positionMillis = positionMillis,
        audioStreamId = audioStreamId,
        subtitleStreamId = subtitleStreamId,
        playback = playback,
        startedAt = existing?.startedAt ?: Instant.now(),
        updatedAt = Instant.now(),
    )
}
