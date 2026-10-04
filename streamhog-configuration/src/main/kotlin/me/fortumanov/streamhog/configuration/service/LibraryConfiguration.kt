package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component
import java.nio.file.Path

@Component
class LibraryConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.Library

    val metadataDirectory: Path
        get() = Path.of(config.getString(keys.METADATA_DIRECTORY))

    val imageRefreshDays: Long
        get() = config.getInt(keys.IMAGE_REFRESH_DAYS).toLong()

    val scanThreads: Int
        get() = config.getInt(keys.SCAN_THREADS)

    val ffprobeProbeSize: String?
        get() = config.getString(keys.FFPROBE_PROBE_SIZE).ifBlank { null }

    val ffprobeAnalyzeDuration: String?
        get() = config.getString(keys.FFPROBE_ANALYZE_DURATION).ifBlank { null }
}
