package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.DailyWatchTime
import me.fortumanov.streamhog.library.domain.WatchTime
import me.fortumanov.streamhog.library.domain.api.UserWatchTimeResponse
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Repository
interface WatchTimeRepository : JpaRepository<WatchTime, Long> {

    @Modifying
    @Transactional
    @Query(
        """update WatchTime wt
            set wt.watchedMillis = wt.watchedMillis + :millis
            where wt.user.id = :userId
              and wt.mediaItem.id = :mediaItemId
              and wt.watchedOn = :day"""
    )
    fun add(userId: Long, mediaItemId: Long, day: LocalDate, millis: Long): Int

    @Query(
        """select new me.fortumanov.streamhog.library.domain.DailyWatchTime(
            wt.watchedOn,
            wt.mediaItem.id,
            v.tvShowId,
            coalesce(v.tvShowTitle, v.title),
            wt.watchedMillis
        ) from WatchTime wt
            left join VideoMediaItemInfoView v on v.id = wt.mediaItem.id
            where wt.watchedOn >= :since
              and (:userId is null or wt.user.id = :userId)
            order by wt.watchedOn"""
    )
    fun findDaily(since: LocalDate, userId: Long?): List<DailyWatchTime>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.api.UserWatchTimeResponse(
            wt.user.id,
            wt.user.username,
            sum(wt.watchedMillis)
        ) from WatchTime wt
            where wt.watchedOn >= :since
              and (:userId is null or wt.user.id = :userId)
            group by wt.user.id, wt.user.username
            order by sum(wt.watchedMillis) desc, wt.user.username"""
    )
    fun findByUser(since: LocalDate, userId: Long?): List<UserWatchTimeResponse>
}
