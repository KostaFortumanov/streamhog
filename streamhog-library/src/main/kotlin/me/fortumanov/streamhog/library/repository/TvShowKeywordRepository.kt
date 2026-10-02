package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowKeyword
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface TvShowKeywordRepository : JpaRepository<TvShowKeyword, Long> {

    @Modifying
    @Query("delete from TvShowKeyword x where x.tvShow.id = :tvShowId")
    fun deleteByTvShowId(tvShowId: Long): Int
}
