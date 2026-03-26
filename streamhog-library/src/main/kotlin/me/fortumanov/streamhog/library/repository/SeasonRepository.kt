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

    @Modifying
    @Transactional
    @Query("update Season s set s.image = :image where s.id = :id")
    fun updateImage(id: Long, image: Image?)
}
