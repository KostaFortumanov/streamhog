package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.EpisodePerson
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface EpisodePersonRepository : JpaRepository<EpisodePerson, Long> {

    fun findByEpisodeId(episodeId: Long): List<EpisodePerson>
}
