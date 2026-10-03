package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.UserConfigKeys
import org.springframework.stereotype.Component

@Component
class UserPlaybackConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = UserConfigKeys.Playback

    fun seekBackSeconds(userId: Long): Int = config.getInt(userId, keys.SEEK_BACK_SECONDS)

    fun seekForwardSeconds(userId: Long): Int = config.getInt(userId, keys.SEEK_FORWARD_SECONDS)
}
