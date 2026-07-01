package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MovieGenre
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MovieGenreRepository : JpaRepository<MovieGenre, Long> {

    @Query("select mg.genre.name from MovieGenre mg where mg.movie.id = :movieId")
    fun findGenreNamesByMovieId(movieId: Long): List<String>
}
