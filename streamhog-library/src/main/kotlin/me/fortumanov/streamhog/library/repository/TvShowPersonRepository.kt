package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.TvShowPerson
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface TvShowPersonRepository : JpaRepository<TvShowPerson, Long> {

    fun findByTvShowIdOrderBySort(tvShowId: Long): List<TvShowPerson>

    fun findByPersonId(personId: Long): List<TvShowPerson>
}
