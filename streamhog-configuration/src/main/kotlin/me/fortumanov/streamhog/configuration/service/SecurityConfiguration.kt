package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component

@Component
class SecurityConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.Security

    val secureAuthCookie: Boolean
        get() = config.getBoolean(keys.SECURE_AUTH_COOKIE)
}
