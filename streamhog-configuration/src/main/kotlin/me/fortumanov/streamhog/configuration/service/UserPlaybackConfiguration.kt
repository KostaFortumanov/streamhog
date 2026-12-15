package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.UserConfigKeys
import org.springframework.stereotype.Component

@Component
class UserPlaybackConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = UserConfigKeys.Playback

    fun seekBackSeconds(userId: Long): Int = config.getInt(userId, keys.SEEK_BACK_SECONDS)

    fun seekForwardSeconds(userId: Long): Int = config.getInt(userId, keys.SEEK_FORWARD_SECONDS)

    fun autoplayEnabled(userId: Long): Boolean = config.getBoolean(userId, keys.AUTOPLAY_ENABLED)

    fun idleCheckEnabled(userId: Long): Boolean = config.getBoolean(userId, keys.IDLE_CHECK_ENABLED)

    fun idleCheckMinutes(userId: Long): Int = config.getInt(userId, keys.IDLE_CHECK_MINUTES)

    fun idleCheckEpisodes(userId: Long): Int = config.getInt(userId, keys.IDLE_CHECK_EPISODES)
}
