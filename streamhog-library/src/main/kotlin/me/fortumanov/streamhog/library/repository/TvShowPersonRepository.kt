package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowPerson
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface TvShowPersonRepository : JpaRepository<TvShowPerson, Long> {

    fun findByTvShowIdOrderBySort(tvShowId: Long): List<TvShowPerson>

    fun findByPersonId(personId: Long): List<TvShowPerson>

    @Modifying
    @Query("delete from TvShowPerson x where x.tvShow.id = :tvShowId")
    fun deleteByTvShowId(tvShowId: Long): Int
}
