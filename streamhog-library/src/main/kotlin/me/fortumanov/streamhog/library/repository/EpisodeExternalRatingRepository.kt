package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.EpisodeExternalRating
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface EpisodeExternalRatingRepository : JpaRepository<EpisodeExternalRating, Long> {

    fun findByEpisodeId(episodeId: Long): List<EpisodeExternalRating>
}
