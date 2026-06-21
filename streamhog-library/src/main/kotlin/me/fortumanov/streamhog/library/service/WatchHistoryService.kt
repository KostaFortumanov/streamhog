package me.fortumanov.streamhog.library.service

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemType
import me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory
import me.fortumanov.streamhog.library.domain.WatchHistory
import me.fortumanov.streamhog.library.domain.api.MediaCardItemResponse
import me.fortumanov.streamhog.library.repository.WatchHistoryRepository
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.stereotype.Service

@Service
class WatchHistoryService(
    private val watchHistoryRepository: WatchHistoryRepository,
    private val imageUrlService: ImageUrlService,
) {

    fun findContinueWatching(user: StreamhogUser): List<MediaCardItemResponse> =
        watchHistoryRepository.findContinueWatching(user.id).map(::toMediaCardItemResponse)

    fun findNextUp(user: StreamhogUser): List<MediaCardItemResponse> =
        watchHistoryRepository.findNextUp(user.id).map(::toMediaCardItemResponse)

    @Transactional
    fun updateWatchProgress(mediaItem: MediaItem, user: StreamhogUser, playbackPositionMillis: Long) {
        val existing = watchHistoryRepository.findByMediaItemIdAndUserId(mediaItem.id, user.id)
        val fullyWatched = isFullyWatched(mediaItem.durationMillis, playbackPositionMillis)
        val watched = existing?.watched == true || fullyWatched
        val continueWatching = includeInContinueWatching(mediaItem.durationMillis, playbackPositionMillis)
        val shouldIncrementPlayCount = fullyWatched && (existing?.watched != true || existing.continueWatching)

        if (existing != null) {
            watchHistoryRepository.updateProgress(
                id = existing.id,
                playbackPositionMillis = playbackPositionMillis,
                watched = watched,
                continueWatching = continueWatching,
                playCount = existing.playCount + if (shouldIncrementPlayCount) 1 else 0,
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
                    audioIndex = null,
                    subtitleIndex = null,
                )
            )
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

    private fun toMediaCardItemResponse(item: MediaItemWithWatchHistory) = with(item) {
        val title = when (type) {
            MediaItemType.EPISODE -> tvShowTitle
            MediaItemType.MOVIE -> movieTitle
        }.orEmpty()
        val subTitle = when (type) {
            MediaItemType.EPISODE -> {
                val seasonNumber = seasonNumber?.toString()?.padStart(2, '0')
                val episodeNumber = episodeNumber?.toString()?.padStart(2, '0')

                listOfNotNull(
                    episodeTitle,
                    "S${seasonNumber}E$episodeNumber"
                ).joinToString(" - ")
            }

            MediaItemType.MOVIE -> releaseDate?.year?.toString().orEmpty()
        }
        val imageUrl = when (type) {
            MediaItemType.EPISODE -> {
                val episodeImageUrl = if (episodeId != null && episodeThumbnailId != null) {
                    imageUrlService.episodeImageUrl(episodeId, episodeThumbnailId)
                } else {
                    null
                }
                val tvShowImageUrl = if (tvShowId != null && tvShowThumbnailId != null) {
                    imageUrlService.tvShowImageUrl(tvShowId, tvShowThumbnailId)
                } else {
                    null
                }

                if (PREFER_EPISODE_THUMBNAIL) {
                    episodeImageUrl ?: tvShowImageUrl
                } else {
                    tvShowImageUrl ?: episodeImageUrl
                }
            }

            MediaItemType.MOVIE -> if (movieId != null && movieThumbnailId != null) {
                imageUrlService.movieImageUrl(movieId, movieThumbnailId)
            } else {
                null
            }
        }

        MediaCardItemResponse(
            mediaItemId = mediaItemId,
            type = type,
            title = title,
            subtitle = subTitle,
            progressPercentage = if (durationMillis > 0 && positionMillis > 0) {
                (positionMillis * 100 / durationMillis).toInt().coerceIn(0..100)
            } else 0,
            watched = watched,
            imageUrl = imageUrl,
            tvShowId = tvShowId,
        )
    }

    // TODO configs
    companion object {

        private const val SHORT_VIDEO_THRESHOLD_MILLIS = 300_000L
        private const val MIN_WATCHED_MILLIS = 30_000L
        private const val WATCH_THRESHOLD_FRACTION = 0.05
        private const val PREFER_EPISODE_THUMBNAIL = true
    }
}
