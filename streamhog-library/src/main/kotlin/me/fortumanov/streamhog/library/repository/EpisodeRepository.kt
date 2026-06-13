package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Episode
import me.fortumanov.streamhog.library.domain.Image
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface EpisodeRepository : JpaRepository<Episode, Long> {

    @Modifying
    @Transactional
    @Query("update Episode e set e.image = :image where e.id = :id")
    fun updateImage(id: Long, image: Image?): Int

    @Query("""select e.mediaItem.id 
        from Episode e
        where e.season.tvShow.id = :tvShowId and (e.season.number, e.number) > (:season, :episode)
        order by e.season.number, e.number
        limit 1
        """)
    fun findNextEpisodeMediaItemId(tvShowId: Long, season: Int, episode: Int): Long?

    @Query("""select e.mediaItem.id 
        from Episode e
        where e.season.tvShow.id = :tvShowId and (e.season.number, e.number) < (:season, :episode)
        order by e.season.number desc, e.number desc
        limit 1
        """)
    fun findPrevEpisodeMediaItemId(tvShowId: Long, season: Int, episode: Int): Long?
}
