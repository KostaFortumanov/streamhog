package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MovieExternalRating
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MovieExternalRatingRepository : JpaRepository<MovieExternalRating, Long> {

    fun findByMovieId(movieId: Long): List<MovieExternalRating>

    @Modifying
    @Query("delete from MovieExternalRating x where x.movie.id = :movieId")
    fun deleteByMovieId(movieId: Long): Int
}
