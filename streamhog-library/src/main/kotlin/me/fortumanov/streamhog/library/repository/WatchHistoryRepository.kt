package me.fortumanov.streamhog.library.repository

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.library.domain.WatchHistory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface WatchHistoryRepository : JpaRepository<WatchHistory, Long> {

    fun findByMediaItemIdAndUserId(mediaItemId: Long, userId: Long): WatchHistory?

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
