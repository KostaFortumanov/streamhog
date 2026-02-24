package me.fortumanov.streamhog.security.service

import me.fortumanov.streamhog.security.domain.StreamhogSession
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.repository.StreamhogSessionRepository
import me.fortumanov.streamhog.commons.util.loggerFor
import org.springframework.stereotype.Service

@Service
class SessionService(
    private val repository: StreamhogSessionRepository,
    private val tokenService: TokenService,
) {

    val logger = loggerFor<SessionService>()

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

    fun revokeSession(username: String, token: String) {
        logger.info("Revoking session for user [{}]", username)
        repository.deleteByUserUsernameAndToken(username, token)
    }
}
