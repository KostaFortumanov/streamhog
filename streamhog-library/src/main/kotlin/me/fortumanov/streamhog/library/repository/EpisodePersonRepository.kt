package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.EpisodePerson
import me.fortumanov.streamhog.library.domain.api.PersonCreditResponse
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface EpisodePersonRepository : JpaRepository<EpisodePerson, Long> {

    fun findByEpisodeId(episodeId: Long): List<EpisodePerson>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.api.PersonCreditResponse(
            ts.id,
            ts.title,
            me.fortumanov.streamhog.library.domain.LibraryType.TV_SHOWS,
            cast(year(e.releaseDate) as string),
            ep.role,
            (select count(distinct ep3.episode.id)
                from EpisodePerson ep3
                where ep3.person.id = :personId
                and ep3.episode.season.tvShow = s.tvShow)
        )
        from EpisodePerson ep
            join ep.episode e
            join e.season s
            join s.tvShow ts
        where ep.person.id = :personId
        and exists (
            select 1
            from Episode ae
                join UserMediaAccessView a on a.mediaItemId = ae.mediaItem.id
            where ae.season.tvShow = s.tvShow and a.userId = :userId
        )
        and not exists (
            select 1
            from EpisodePerson ep2
                join ep2.episode e2
                join e2.season s2
            where ep2.person.id = :personId
            and s2.tvShow = s.tvShow
            and (s2.number < s.number or (s2.number = s.number and e2.number < e.number) 
                or (s2.number = s.number and e2.number = e.number and ep2.sort < ep.sort))
        )
        """
    )
    fun findTvCreditsByPerson(personId: Long, userId: Long): List<PersonCreditResponse>

    @Modifying
    @Query("delete from EpisodePerson x where x.episode.id = :episodeId")
    fun deleteByEpisodeId(episodeId: Long): Int
}
