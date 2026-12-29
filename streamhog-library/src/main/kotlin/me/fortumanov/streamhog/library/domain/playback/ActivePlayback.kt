package me.fortumanov.streamhog.library.domain.playback

import me.fortumanov.streamhog.library.domain.api.PlaybackResponse
import java.time.Duration
import java.time.Instant

data class ActivePlayback(
    val key: ActivePlaybackKey,
    val username: String,
    val deviceName: String,
    val state: PlaybackState,
    val positionMillis: Long,
    val audioStreamId: Long?,
    val subtitleStreamId: Long?,
    val playback: PlaybackResponse?,
    val startedAt: Instant,
    val updatedAt: Instant,
) {

    fun watchedMillis(newPositionMillis: Long, now: Instant): Long =
        if (state == PlaybackState.PLAYING) {
            minOf(newPositionMillis - positionMillis, Duration.between(updatedAt, now).toMillis()).coerceAtLeast(0)
        } else {
            0
        }
}
