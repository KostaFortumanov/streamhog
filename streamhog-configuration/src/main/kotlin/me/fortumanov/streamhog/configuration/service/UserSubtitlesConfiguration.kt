package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.SubtitleEdgeStyle
import me.fortumanov.streamhog.configuration.domain.SubtitleFontSize
import me.fortumanov.streamhog.configuration.domain.UserConfigKeys
import org.springframework.stereotype.Component

@Component
class UserSubtitlesConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = UserConfigKeys.Subtitles

    fun preferredLanguage(userId: Long): String? = config.getString(userId, keys.PREFERRED_LANGUAGE).ifEmpty { null }

    fun fontSize(userId: Long): SubtitleFontSize = config.getEnum(userId, keys.FONT_SIZE)

    fun textColor(userId: Long): String = config.getString(userId, keys.TEXT_COLOR)

    fun backgroundColor(userId: Long): String = config.getString(userId, keys.BACKGROUND_COLOR)

    fun backgroundOpacity(userId: Long): Int = config.getInt(userId, keys.BACKGROUND_OPACITY)

    fun edgeStyle(userId: Long): SubtitleEdgeStyle = config.getEnum(userId, keys.EDGE_STYLE)
}
