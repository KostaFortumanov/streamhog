package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowExternalRating
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface TvShowExternalRatingRepository : JpaRepository<TvShowExternalRating, Long> {

    fun findByTvShowId(tvShowId: Long): List<TvShowExternalRating>
}
