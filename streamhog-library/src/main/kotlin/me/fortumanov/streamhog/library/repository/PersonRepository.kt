package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Person
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface PersonRepository : JpaRepository<Person, Long> {

    fun findAllByNameIn(names: List<String>): List<Person>

    /** People stay in the database when their last title is removed, those are not counted. */
    @Query(
        """select count(p) from Person p
            where exists (select 1 from MoviePerson mp where mp.person = p)
               or exists (select 1 from TvShowPerson tsp where tsp.person = p)
               or exists (select 1 from EpisodePerson ep where ep.person = p)"""
    )
    fun countCredited(): Long

    @Modifying
    @Transactional
    @Query("update Person p set p.image = :image where p.id = :id")
    fun updateImage(id: Long, image: Image?)
}
