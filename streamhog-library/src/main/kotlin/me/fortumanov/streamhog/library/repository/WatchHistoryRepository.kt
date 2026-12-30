package me.fortumanov.streamhog.library.repository

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory
import me.fortumanov.streamhog.library.domain.RecentWatch
import me.fortumanov.streamhog.library.domain.WatchHistory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface WatchHistoryRepository : JpaRepository<WatchHistory, Long> {

    fun findByMediaItemIdAndUserId(mediaItemId: Long, userId: Long): WatchHistory?

    @Query(
        """select wh from WatchHistory wh
            join Episode e on e.mediaItem.id = wh.mediaItem.id
            where wh.user.id = :userId
              and e.season.tvShow.id = :tvShowId
              and wh.mediaItem.id <> :mediaItemId
              and (wh.audioStream is not null or wh.subtitleStream is not null)
            order by wh.lastPlayed desc
            limit 1"""
    )
    fun findLastPlayedInTvShow(userId: Long, tvShowId: Long, mediaItemId: Long): WatchHistory?

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            wh.mediaItem.id,
            wh.mediaItem.type,
            wh.mediaItem.durationMillis,
            wh.playbackPositionMillis,
            wh.watched,
            wh.continueWatching,
            wh.lastPlayed,
            coalesce(m.releaseDate, e.releaseDate),
            coalesce(m.overview, e.overview),
            m.id,
            m.title,
            m.thumbnail.id,
            e.season.tvShow.id,
            e.season.tvShow.title,
            e.season.tvShow.thumbnail.id,
            e.season.number,
            e.id,
            e.number,
            e.endNumber,
            e.image.id,
            e.title
        ) from WatchHistory wh
            left join Movie m on wh.mediaItem.id = m.mediaItem.id
            left join Episode e on wh.mediaItem.id = e.mediaItem.id
            left join e.season
            left join e.season.tvShow
            where wh.continueWatching and wh.user.id = :userId
              and exists (
                select 1 from UserMediaAccessView a
                    where a.mediaItemId = wh.mediaItem.id and a.userId = :userId
              )
            order by wh.lastPlayed desc
            """
    )
    fun findContinueWatching(userId: Long): List<MediaItemWithWatchHistory>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            mi.id,
            mi.type,
            mi.durationMillis,
            0,
            false,
            false,
            (select max(lpw.lastPlayed) from WatchHistory lpw
                join Episode lpe on lpw.mediaItem.id = lpe.mediaItem.id
                where lpw.user.id = :userId and lpe.season.tvShow.id = ts.id) as last_played,
            e.releaseDate,
            e.overview,
            null,
            null,
            null,
            ts.id,
            ts.title,
            ts.thumbnail.id,
            s.number,
            e.id,
            e.number,
            e.endNumber,
            e.image.id,
            e.title
        ) from NextUpView nuv
            join MediaItem mi on mi.id = nuv.mediaItemId
            join Episode e on e.mediaItem.id = mi.id
            join e.season s
            join s.tvShow ts
            left join ts.thumbnail
            left join e.image
            left join WatchHistory wh on wh.mediaItem.id = nuv.mediaItemId and wh.user.id = :userId
            where nuv.userId = :userId
              and coalesce(wh.continueWatching, false) = false
            order by 7 desc"""
    )
    fun findNextUp(userId: Long): List<MediaItemWithWatchHistory>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            mi.id,
            mi.type,
            mi.durationMillis,
            coalesce(wh.playbackPositionMillis, 0),
            coalesce(wh.watched, false),
            coalesce(wh.continueWatching, false),
            wh.lastPlayed,
            e.releaseDate,
            e.overview,
            null,
            null,
            null,
            ts.id,
            ts.title,
            ts.thumbnail.id,
            s.number,
            e.id,
            e.number,
            e.endNumber,
            e.image.id,
            e.title
        ) from NextUpView nuv
            join MediaItem mi on mi.id = nuv.mediaItemId
            join Episode e on e.mediaItem.id = mi.id
            join e.season s
            join s.tvShow ts
            left join ts.thumbnail
            left join e.image
            left join WatchHistory wh on wh.mediaItem.id = nuv.mediaItemId and wh.user.id = :userId
            where nuv.userId = :userId
              and ts.id = :tvShowId"""
    )
    fun findNextUpForShow(userId: Long, tvShowId: Long): MediaItemWithWatchHistory?

    @Query(
        value = """select new me.fortumanov.streamhog.library.domain.RecentWatch(
            wh.id,
            wh.user.username,
            v,
            wh.playbackPositionMillis,
            wh.watched,
            wh.continueWatching,
            wh.lastStreamed
        ) from WatchHistory wh
            join VideoMediaItemInfoView v on v.id = wh.mediaItem.id
            where wh.lastStreamed >= :since
              and (:userId is null or wh.user.id = :userId)
            order by wh.lastStreamed desc, wh.id desc""",
        countQuery = """select count(wh.id) from WatchHistory wh
            join VideoMediaItemInfoView v on v.id = wh.mediaItem.id
            where wh.lastStreamed >= :since
              and (:userId is null or wh.user.id = :userId)""",
    )
    fun findRecentlyWatched(userId: Long?, since: LocalDateTime, pageable: Pageable): Page<RecentWatch>

    @Modifying
    @Transactional
    @Query(
        """
        update WatchHistory wh
        set wh.playbackPositionMillis = :playbackPositionMillis,
            wh.watched = :watched,
            wh.continueWatching = :continueWatching,
            wh.lastPlayed = :lastPlayed,
            wh.lastStreamed = :lastStreamed,
            wh.playCount = :playCount,
            wh.audioStream = :audioStream,
            wh.subtitleStream = :subtitleStream
        where wh.id = :id
        """
    )
    fun updateProgress(
        id: Long,
        playbackPositionMillis: Long,
        watched: Boolean,
        continueWatching: Boolean,
        playCount: Int,
        audioStream: MediaItemStream?,
        subtitleStream: MediaItemStream?,
        lastStreamed: LocalDateTime?,
        lastPlayed: LocalDateTime = LocalDateTime.now(),
    ): Int
}
