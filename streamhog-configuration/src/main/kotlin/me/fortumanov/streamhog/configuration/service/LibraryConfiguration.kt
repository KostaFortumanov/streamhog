package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component

@Component
class LibraryConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.Library

    val imageRefreshDays: Long
        get() = config.getInt(keys.IMAGE_REFRESH_DAYS).toLong()

    val ffprobeProbeSize: String?
        get() = config.getString(keys.FFPROBE_PROBE_SIZE).ifBlank { null }

    val ffprobeAnalyzeDuration: String?
        get() = config.getString(keys.FFPROBE_ANALYZE_DURATION).ifBlank { null }
}
