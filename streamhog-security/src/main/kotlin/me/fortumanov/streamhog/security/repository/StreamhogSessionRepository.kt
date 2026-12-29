package me.fortumanov.streamhog.security.repository

import me.fortumanov.streamhog.security.domain.StreamhogSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Repository
interface StreamhogSessionRepository : JpaRepository<StreamhogSession, Long> {

    @Query("select s from StreamhogSession s join fetch s.user where s.token = :token")
    fun findByToken(token: String): StreamhogSession?

    @Query("select s from StreamhogSession s join fetch s.user order by coalesce(s.lastUsed, s.dateCreated) desc, s.id desc")
    fun findAllByMostRecentlyUsed(): List<StreamhogSession>

    @Modifying
    @Transactional
    @Query("update StreamhogSession s set s.lastUsed = :lastUsed where s.id = :id")
    fun updateLastUsed(id: Long, lastUsed: LocalDateTime): Int

    @Modifying
    @Transactional
    @Query("delete from StreamhogSession s where s.user.username = :username and s.token = :token")
    fun deleteByUserUsernameAndToken(username: String, token: String): Int

    @Modifying
    @Transactional
    @Query("delete from StreamhogSession s where s.id = :id")
    fun deleteBySessionId(id: Long): Int

    @Modifying
    @Transactional
    @Query("delete from StreamhogSession s where s.user.id = :userId")
    fun deleteByUserId(userId: Long): Int

    @Modifying
    @Transactional
    @Query("delete from StreamhogSession s where s.user.id = :userId and s.token <> :token")
    fun deleteByUserIdAndTokenNot(userId: Long, token: String): Int
}
