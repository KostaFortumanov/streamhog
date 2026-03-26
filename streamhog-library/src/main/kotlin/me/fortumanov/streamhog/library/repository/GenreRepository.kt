package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Genre
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface GenreRepository : JpaRepository<Genre, Long> {

    fun findAllByNameIn(names: List<String>): List<Genre>
}
