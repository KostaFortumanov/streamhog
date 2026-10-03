package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component

@Component
class TranscodingAudioConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.TranscodingAudio

    val encoder: String
        get() = config.getString(keys.ENCODER)

    val bitrate: String
        get() = config.getString(keys.BITRATE)

    val maxChannels: Int
        get() = config.getInt(keys.MAX_CHANNELS)
}
