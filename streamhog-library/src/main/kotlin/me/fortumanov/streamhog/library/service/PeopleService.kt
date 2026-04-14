package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.Person
import me.fortumanov.streamhog.library.repository.PersonRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service

@Service
class PeopleService(private val repository: PersonRepository) {

    fun findPersonById(id: Long): Person? = repository.findByIdOrNull(id)
}
