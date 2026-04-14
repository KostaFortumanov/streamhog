package me.fortumanov.streamhog.security.repository

import me.fortumanov.streamhog.security.domain.StreamhogSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface StreamhogSessionRepository : JpaRepository<StreamhogSession, Long> {

    @Query("select s from StreamhogSession s join fetch s.user where s.token = :token")
    fun findByToken(token: String): StreamhogSession?

    fun deleteByUserUsernameAndToken(username: String, token: String)
}
