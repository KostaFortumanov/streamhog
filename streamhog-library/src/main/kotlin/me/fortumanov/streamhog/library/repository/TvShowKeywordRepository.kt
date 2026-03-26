package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowKeyword
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface TvShowKeywordRepository : JpaRepository<TvShowKeyword, Long>
