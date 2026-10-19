package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.TvShow
import me.fortumanov.streamhog.library.domain.TvShowStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface TvShowRepository : JpaRepository<TvShow, Long> {

    fun findByPath(path: String): TvShow?

    @Modifying
    @Transactional
    @Query(
        """update TvShow ts set 
            ts.poster = :poster,
            ts.backdrop = :backdrop,
            ts.thumbnail = :thumbnail,
            ts.logo = :logo
        where ts.id = :id"""
    )
    fun updateImages(id: Long, poster: Image?, backdrop: Image?, thumbnail: Image?, logo: Image?): Int

    @Modifying
    @Transactional
    @Query("update TvShow ts set ts.status = :status where ts.id = :id")
    fun updateStatus(id: Long, status: TvShowStatus?): Int
}
