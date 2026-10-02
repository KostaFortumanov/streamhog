package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.EpisodeExternalRating
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface EpisodeExternalRatingRepository : JpaRepository<EpisodeExternalRating, Long> {

    fun findByEpisodeId(episodeId: Long): List<EpisodeExternalRating>

    @Modifying
    @Query("delete from EpisodeExternalRating x where x.episode.id = :episodeId")
    fun deleteByEpisodeId(episodeId: Long): Int
}
