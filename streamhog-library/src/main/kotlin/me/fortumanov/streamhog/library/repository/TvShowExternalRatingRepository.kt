package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowExternalRating
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface TvShowExternalRatingRepository : JpaRepository<TvShowExternalRating, Long> {

    fun findByTvShowId(tvShowId: Long): List<TvShowExternalRating>

    @Modifying
    @Query("delete from TvShowExternalRating x where x.tvShow.id = :tvShowId")
    fun deleteByTvShowId(tvShowId: Long): Int
}
