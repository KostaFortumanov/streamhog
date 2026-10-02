package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MoviePerson
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MoviePersonRepository : JpaRepository<MoviePerson, Long> {

    fun findByMovieId(movieId: Long): List<MoviePerson>

    fun findByPersonId(personId: Long): List<MoviePerson>

    @Modifying
    @Query("delete from MoviePerson x where x.movie.id = :movieId")
    fun deleteByMovieId(movieId: Long): Int
}
