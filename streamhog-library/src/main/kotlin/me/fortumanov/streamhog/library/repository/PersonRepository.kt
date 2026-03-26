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

    @Modifying
    @Transactional
    @Query("update Person p set p.image = :image where p.id = :id")
    fun updateImage(id: Long, image: Image?)
}
