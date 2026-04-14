package me.fortumanov.streamhog.security.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.security.domain.StreamhogSession
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.repository.StreamhogSessionRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service

@Service
class SessionService(
    private val repository: StreamhogSessionRepository,
    private val tokenService: TokenService,
) {

    val logger = loggerFor<SessionService>()

    @Cacheable(CacheKeys.SESSION_BY_TOKEN, key = "#token")
    fun findSessionByToken(token: String): StreamhogSession? =
        repository.findByToken(tokenService.hashSHA256(token))

    fun createSession(user: StreamhogUser, deviceName: String?): String {
        logger.info("Creating session for user [{}]", user.username)
        return tokenService.generateToken().also {
            repository.save(
                StreamhogSession(
                    id = 0L,
                    user = user,
                    token = tokenService.hashSHA256(it),
                    deviceName = deviceName ?: "Unknown device"
                )
            )
        }
    }

    @CacheEvict(CacheKeys.SESSION_BY_TOKEN, key = "#token")
    fun revokeSession(username: String, token: String) {
        logger.info("Revoking session for user [{}]", username)
        repository.deleteByUserUsernameAndToken(username, token)
    }
}
