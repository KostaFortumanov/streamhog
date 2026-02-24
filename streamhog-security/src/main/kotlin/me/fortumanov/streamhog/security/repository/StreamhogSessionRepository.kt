package me.fortumanov.streamhog.security.repository

import me.fortumanov.streamhog.security.entity.StreamhogSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface StreamhogSessionRepository : JpaRepository<StreamhogSession, Long> {
    fun findByToken(token: String): StreamhogSession?

    fun deleteByUserUsernameAndToken(username: String, token: String)
}
