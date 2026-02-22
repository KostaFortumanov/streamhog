package me.fortumanov.streamhog.repository

import me.fortumanov.streamhog.enitity.StreamhogUser
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface StreamhogUserRepository : JpaRepository<StreamhogUser, Long> {

    fun findByUsername(username: String): StreamhogUser?
}
