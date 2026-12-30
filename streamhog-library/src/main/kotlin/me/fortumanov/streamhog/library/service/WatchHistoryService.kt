package me.fortumanov.streamhog.library.service

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.configuration.service.PlaybackConfiguration
import me.fortumanov.streamhog.configuration.service.UserHomeConfiguration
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
    private val playbackConfiguration: PlaybackConfiguration,
    private val homeConfiguration: UserHomeConfiguration,
) {

    fun findContinueWatching(user: StreamhogUser): List<MediaCardItemResponse> {
        val preferEpisodeThumbnail = preferEpisodeThumbnail(user.id)
        return watchHistoryRepository.findContinueWatching(user.id)
            .map { mapper.toMediaCardItemResponse(it, preferEpisodeThumbnail) }
    }

    fun findNextUp(user: StreamhogUser): List<MediaCardItemResponse> {
        val preferEpisodeThumbnail = preferEpisodeThumbnail(user.id)
        return watchHistoryRepository.findNextUp(user.id)
            .map { mapper.toMediaCardItemResponse(it, preferEpisodeThumbnail) }
    }

    fun preferEpisodeThumbnail(userId: Long): Boolean =
        homeConfiguration.preferEpisodeThumbnail(userId)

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
                lastStreamed = LocalDateTime.now(),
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
                    lastStreamed = LocalDateTime.now(),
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
                    lastStreamed = existing.lastStreamed,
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
                        lastStreamed = null,
                    )
                )
            }
        }
    }

    private fun isFullyWatched(durationMillis: Long, positionMillis: Long): Boolean = with(playbackConfiguration) {
        val nearEnd = durationMillis - (durationMillis * watchThresholdFraction).toLong()
        if (durationMillis <= shortVideoThreshold.toMillis()) {
            val required = if (durationMillis > 0) minOf(minWatched.toMillis(), nearEnd) else minWatched.toMillis()
            positionMillis >= required
        } else {
            positionMillis >= nearEnd
        }
    }

    private fun includeInContinueWatching(durationMillis: Long, positionMillis: Long): Boolean =
        with(playbackConfiguration) {
            if (durationMillis <= shortVideoThreshold.toMillis()) {
                false
            } else {
                val buffer = (durationMillis * watchThresholdFraction).toLong()
                positionMillis >= buffer && positionMillis < durationMillis - buffer
            }
        }
}
