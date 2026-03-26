package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowGenre
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface TvShowGenreRepository : JpaRepository<TvShowGenre, Long>
