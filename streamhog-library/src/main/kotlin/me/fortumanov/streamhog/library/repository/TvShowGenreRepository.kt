package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowGenre
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface TvShowGenreRepository : JpaRepository<TvShowGenre, Long> {

    @Query("select tsg.genre.name from TvShowGenre tsg where tsg.tvShow.id = :tvShowId")
    fun findGenreNamesByTvShowId(tvShowId: Long): List<String>
}
