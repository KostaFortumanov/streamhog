package me.fortumanov.streamhog.security.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.security.domain.StreamhogSession
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.repository.StreamhogSessionRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap

@Service
class SessionService(
    private val repository: StreamhogSessionRepository,
    private val tokenService: TokenService,
    private val userAgentParser: UserAgentParser,
) {

    val logger = loggerFor<SessionService>()

    private val lastTouched = ConcurrentHashMap<Long, Instant>()

    @Cacheable(CacheKeys.SESSION_BY_TOKEN, key = "#token")
    fun findSessionByToken(token: String): StreamhogSession? =
        repository.findByToken(tokenService.hashSHA256(token))

    fun findSessions(): List<StreamhogSession> = repository.findAllByMostRecentlyUsed()

    fun touchSession(session: StreamhogSession) {
        val now = Instant.now()
        val previous = lastTouched[session.id]
        if (previous == null || Duration.between(previous, now) >= TOUCH_INTERVAL) {
            lastTouched[session.id] = now
            repository.updateLastUsed(session.id, LocalDateTime.now())
        }
    }

    fun createSession(user: StreamhogUser, userAgent: String?): String {
        logger.info("Creating session for user [{}]", user.username)
        return tokenService.generateToken().also {
            repository.save(
                StreamhogSession(
                    id = 0L,
                    user = user,
                    token = tokenService.hashSHA256(it),
                    deviceName = userAgentParser.deviceName(userAgent),
                )
            )
        }
    }

    @CacheEvict(CacheKeys.SESSION_BY_TOKEN, key = "#token")
    fun revokeSession(username: String, token: String) {
        logger.info("Revoking session for user [{}]", username)
        repository.deleteByUserUsernameAndToken(username, tokenService.hashSHA256(token))
    }

    @CacheEvict(CacheKeys.SESSION_BY_TOKEN, allEntries = true)
    fun revokeSession(id: Long): Boolean {
        logger.info("Revoking session [{}]", id)
        lastTouched.remove(id)
        return repository.deleteBySessionId(id) > 0
    }

    @CacheEvict(CacheKeys.SESSION_BY_TOKEN, allEntries = true)
    fun revokeAllSessions(user: StreamhogUser) {
        logger.info("Revoking all sessions for user [{}]", user.username)
        repository.deleteByUserId(user.id)
    }

    @CacheEvict(CacheKeys.SESSION_BY_TOKEN, allEntries = true)
    fun revokeOtherSessions(user: StreamhogUser, currentToken: String) {
        logger.info("Revoking other sessions for user [{}]", user.username)
        repository.deleteByUserIdAndTokenNot(user.id, tokenService.hashSHA256(currentToken))
    }

    companion object {

        private val TOUCH_INTERVAL = Duration.ofMinutes(5)
    }
}
