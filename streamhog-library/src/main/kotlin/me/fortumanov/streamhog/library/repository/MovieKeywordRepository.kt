package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MovieKeyword
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface MovieKeywordRepository : JpaRepository<MovieKeyword, Long> {

    @Modifying
    @Query("delete from MovieKeyword x where x.movie.id = :movieId")
    fun deleteByMovieId(movieId: Long): Int
}
