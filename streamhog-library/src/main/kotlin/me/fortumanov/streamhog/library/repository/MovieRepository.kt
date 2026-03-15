package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Movie
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface MovieRepository : JpaRepository<Movie, Long>
