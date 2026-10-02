package me.fortumanov.streamhog.library.service

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.WatchHistory
import me.fortumanov.streamhog.library.domain.api.MediaCardItemResponse
import me.fortumanov.streamhog.library.repository.MediaItemRepository
import me.fortumanov.streamhog.library.repository.MediaItemStreamRepository
import me.fortumanov.streamhog.library.repository.WatchHistoryRepository
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class WatchHistoryService(
    private val mediaItemRepository: MediaItemRepository,
    private val mediaItemStreamRepository: MediaItemStreamRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val mapper: Mapper,
) {

    fun findContinueWatching(user: StreamhogUser): List<MediaCardItemResponse> =
        watchHistoryRepository.findContinueWatching(user.id).map(mapper::toMediaCardItemResponse)

    fun findNextUp(user: StreamhogUser): List<MediaCardItemResponse> =
        watchHistoryRepository.findNextUp(user.id).map(mapper::toMediaCardItemResponse)

    @Transactional
    fun updateWatchProgress(
        mediaItem: MediaItem,
        user: StreamhogUser,
        playbackPositionMillis: Long,
        audioId: Long?,
        subtitleId: Long?,
    ) {
        val existing = watchHistoryRepository.findByMediaItemIdAndUserId(mediaItem.id, user.id)
        val fullyWatched = isFullyWatched(mediaItem.durationMillis, playbackPositionMillis)
        val watched = existing?.watched == true || fullyWatched
        val continueWatching = includeInContinueWatching(mediaItem.durationMillis, playbackPositionMillis)
        val shouldIncrementPlayCount = fullyWatched && (existing?.watched != true || existing.continueWatching)
        val audioStream = audioId?.let { mediaItemStreamRepository.findByIdAndType(audioId, MediaStreamType.AUDIO) }
        val subtitleStream =
            subtitleId?.let { mediaItemStreamRepository.findByIdAndType(subtitleId, MediaStreamType.SUBTITLE) }

        if (existing != null) {
            watchHistoryRepository.updateProgress(
                id = existing.id,
                playbackPositionMillis = playbackPositionMillis,
                watched = watched,
                continueWatching = continueWatching,
                playCount = existing.playCount + if (shouldIncrementPlayCount) 1 else 0,
                audioStream = audioStream,
                subtitleStream = subtitleStream,
            )
        } else {
            watchHistoryRepository.save(
                WatchHistory(
                    id = 0L,
                    mediaItem = mediaItem,
                    user = user,
                    playbackPositionMillis = playbackPositionMillis,
                    watched = watched,
                    continueWatching = continueWatching,
                    playCount = if (shouldIncrementPlayCount) 1 else 0,
                    audioStream = audioStream,
                    subtitleStream = subtitleStream,
                )
            )
        }
    }

    @Transactional
    fun setWatched(mediaItemIds: Collection<Long>, user: StreamhogUser, watched: Boolean) {
        mediaItemIds.forEach { mediaItemId ->
            val existing = watchHistoryRepository.findByMediaItemIdAndUserId(mediaItemId, user.id)
            if (existing != null) {
                watchHistoryRepository.updateProgress(
                    id = existing.id,
                    playbackPositionMillis = 0,
                    watched = watched,
                    continueWatching = false,
                    playCount = existing.playCount + if (watched && !existing.watched) 1 else 0,
                    audioStream = existing.audioStream,
                    subtitleStream = existing.subtitleStream,
                    lastPlayed = if (watched) LocalDateTime.now() else existing.lastPlayed,
                )
            } else if (watched) {
                watchHistoryRepository.save(
                    WatchHistory(
                        id = 0L,
                        mediaItem = mediaItemRepository.getReferenceById(mediaItemId),
                        user = user,
                        playbackPositionMillis = 0,
                        watched = true,
                        continueWatching = false,
                        playCount = 1,
                        audioStream = null,
                        subtitleStream = null,
                    )
                )
            }
        }
    }

    private fun isFullyWatched(durationMillis: Long, positionMillis: Long): Boolean =
        if (durationMillis <= SHORT_VIDEO_THRESHOLD_MILLIS) {
            positionMillis >= MIN_WATCHED_MILLIS
        } else {
            positionMillis >= durationMillis - (durationMillis * WATCH_THRESHOLD_FRACTION)
        }

    private fun includeInContinueWatching(durationMillis: Long, positionMillis: Long): Boolean =
        if (durationMillis <= SHORT_VIDEO_THRESHOLD_MILLIS) {
            false
        } else {
            val buffer = (durationMillis * WATCH_THRESHOLD_FRACTION).toLong()
            positionMillis >= buffer && positionMillis < durationMillis - buffer
        }

    // TODO configs
    companion object {

        private const val SHORT_VIDEO_THRESHOLD_MILLIS = 300_000L
        private const val MIN_WATCHED_MILLIS = 30_000L
        private const val WATCH_THRESHOLD_FRACTION = 0.05
    }
}
