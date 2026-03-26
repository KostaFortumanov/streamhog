package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Keyword
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface KeywordRepository : JpaRepository<Keyword, Long> {

    fun findAllByNameIn(names: List<String>): List<Keyword>
}
