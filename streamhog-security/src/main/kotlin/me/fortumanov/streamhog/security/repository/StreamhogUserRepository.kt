package me.fortumanov.streamhog.security.repository

import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface StreamhogUserRepository : JpaRepository<StreamhogUser, Long> {

    fun findByUsername(username: String): StreamhogUser?

    fun findAllByOrderByIdAsc(): List<StreamhogUser>

    fun existsByUsernameIgnoreCase(username: String): Boolean
}
