package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.UserConfigKeys
import org.springframework.stereotype.Component

@Component
class UserHomeConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = UserConfigKeys.Home

    fun preferEpisodeThumbnail(userId: Long): Boolean = config.getBoolean(userId, keys.PREFER_EPISODE_THUMBNAIL)
}
