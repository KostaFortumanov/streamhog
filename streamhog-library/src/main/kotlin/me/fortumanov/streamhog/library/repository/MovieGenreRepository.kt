package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MovieGenre
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface MovieGenreRepository : JpaRepository<MovieGenre, Long>
