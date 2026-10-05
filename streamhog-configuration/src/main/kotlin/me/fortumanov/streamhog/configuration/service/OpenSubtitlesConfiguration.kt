package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component

@Component
class OpenSubtitlesConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.OpenSubtitles

    val apiKey: String
        get() = config.getString(keys.API_KEY)

    val username: String
        get() = config.getString(keys.USERNAME)

    val password: String
        get() = config.getString(keys.PASSWORD)
}
