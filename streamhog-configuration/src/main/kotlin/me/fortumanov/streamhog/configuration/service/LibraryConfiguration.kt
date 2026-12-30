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

    val watchForChanges: Boolean
        get() = config.getBoolean(keys.WATCH_FOR_CHANGES)

    val watchDelaySeconds: Long
        get() = config.getInt(keys.WATCH_DELAY_SECONDS).toLong()

    val extractThumbnails: Boolean
        get() = config.getBoolean(keys.EXTRACT_THUMBNAILS)

    val ffprobeProbeSize: String?
        get() = config.getString(keys.FFPROBE_PROBE_SIZE).ifBlank { null }

    val ffprobeAnalyzeDuration: String?
        get() = config.getString(keys.FFPROBE_ANALYZE_DURATION).ifBlank { null }
}
