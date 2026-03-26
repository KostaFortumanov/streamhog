package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MovieKeyword
import org.springframework.data.jpa.repository.JpaRepository

interface MovieKeywordRepository : JpaRepository<MovieKeyword, Long>
