package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Season
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface SeasonRepository : JpaRepository<Season, Long> {

    fun findByTvShowIdAndNumberIn(tvShowId: Long, seasonNumbers: List<Int>): List<Season>

    fun findByTvShowIdAndNumber(tvShowId: Long, number: Int): Season?

    @Query("select s from Season s join fetch s.tvShow left join fetch s.image where s.tvShow.id = :tvShowId order by s.number")
    fun findByTvShowId(tvShowId: Long): List<Season>

    @Modifying
    @Transactional
    @Query("update Season s set s.image = :image where s.id = :id")
    fun updateImage(id: Long, image: Image?)
}
