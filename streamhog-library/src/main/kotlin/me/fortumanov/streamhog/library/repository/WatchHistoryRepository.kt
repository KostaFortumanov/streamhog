package me.fortumanov.streamhog.library.repository

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory
import me.fortumanov.streamhog.library.domain.WatchHistory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface WatchHistoryRepository : JpaRepository<WatchHistory, Long> {

    fun findByMediaItemIdAndUserId(mediaItemId: Long, userId: Long): WatchHistory?

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            wh.mediaItem.id,
            wh.mediaItem.type,
            wh.mediaItem.durationMillis,
            wh.playbackPositionMillis,
            wh.watched,
            wh.lastPlayed,
            coalesce(m.releaseDate, e.releaseDate),
            m.id,
            m.title,
            m.thumbnail.id,
            e.season.tvShow.id,
            e.season.tvShow.title,
            e.season.tvShow.thumbnail.id,
            e.season.number,
            e.id,
            e.number,
            e.image.id,
            e.title
        ) from WatchHistory wh
            left join Movie m on wh.mediaItem.id = m.mediaItem.id
            left join Episode e on wh.mediaItem.id = e.mediaItem.id
            left join e.season
            left join e.season.tvShow
            where wh.continueWatching and wh.user.id = :userId
            order by wh.lastPlayed desc
            """
    )
    fun findContinueWatching(userId: Long): List<MediaItemWithWatchHistory>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            nuv.mediaItemId,
            nuv.type,
            nuv.durationMillis,
            0,
            false,
            nuv.lastPlayed,
            nuv.releaseDate,
            null,
            null,
            null,
            nuv.tvShowId,
            nuv.tvShowTitle,
            nuv.tvShowThumbnailId,
            nuv.seasonNumber,
            nuv.episodeId,
            nuv.episodeNumber,
            nuv.episodeThumbnailId,
            nuv.episodeTitle
        ) from NextUpView nuv
        where nuv.userId = :userId
        order by nuv.lastPlayed desc"""
    )
    fun findNextUp(userId: Long): List<MediaItemWithWatchHistory>

    @Modifying
    @Transactional
    @Query(
        """
        update WatchHistory wh
        set wh.playbackPositionMillis = :playbackPositionMillis,
            wh.watched = :watched,
            wh.continueWatching = :continueWatching,
            wh.lastPlayed = :lastPlayed,
            wh.playCount = :playCount
        where wh.id = :id
        """
    )
    fun updateProgress(
        id: Long,
        playbackPositionMillis: Long,
        watched: Boolean,
        continueWatching: Boolean,
        playCount: Int,
        lastPlayed: LocalDateTime = LocalDateTime.now(),
    ): Int
}
