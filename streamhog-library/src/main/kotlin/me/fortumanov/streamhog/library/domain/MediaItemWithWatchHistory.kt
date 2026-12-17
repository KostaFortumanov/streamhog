package me.fortumanov.streamhog.library.domain

import java.time.LocalDate
import java.time.LocalDateTime

data class MediaItemWithWatchHistory(
    val mediaItemId: Long,
    val type: MediaItemType,
    val durationMillis: Long,
    val positionMillis: Long,
    val watched: Boolean,
    val continueWatching: Boolean,
    val lastPlayed: LocalDateTime?,
    val releaseDate: LocalDate?,
    val overview: String?,

    val movieId: Long?,
    val movieTitle: String?,
    val movieThumbnailId: Long?,

    val tvShowId: Long?,
    val tvShowTitle: String?,
    val tvShowThumbnailId: Long?,
    val seasonNumber: Int?,
    val episodeId: Long?,
    val episodeNumber: Int?,
    val episodeEndNumber: Int?,
    val episodeThumbnailId: Long?,
    val episodeTitle: String?,
)
