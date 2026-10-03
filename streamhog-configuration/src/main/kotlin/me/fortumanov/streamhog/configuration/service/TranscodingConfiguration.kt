package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component
import java.nio.file.Path
import java.time.Duration

@Component
class TranscodingConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.Transcoding

    val directory: Path
        get() = Path.of(config.getString(keys.DIRECTORY))

    val cacheDirectory: Path
        get() = Path.of(config.getString(keys.CACHE_DIRECTORY))

    val ffmpegPath: String
        get() = config.getString(keys.FFMPEG_PATH)

    val ffprobePath: String
        get() = config.getString(keys.FFPROBE_PATH)

    val segmentLengthSeconds: Double
        get() = config.getDouble(keys.SEGMENT_LENGTH_SECONDS)

    val idleTimeout: Duration
        get() = Duration.ofMinutes(config.getLong(keys.IDLE_TIMEOUT_MINUTES))

    val restartThreshold: Duration
        get() = Duration.ofSeconds(config.getLong(keys.RESTART_THRESHOLD_SECONDS))

    val segmentTimeout: Duration
        get() = Duration.ofSeconds(config.getLong(keys.SEGMENT_TIMEOUT_SECONDS))

    val keyframeTimeout: Duration
        get() = Duration.ofSeconds(config.getLong(keys.KEYFRAME_TIMEOUT_SECONDS))

    val maxConcurrentJobs: Int
        get() = config.getInt(keys.MAX_CONCURRENT_JOBS)

    val copyVideoCodecs: Set<String>
        get() = config.getList(keys.COPY_VIDEO_CODECS).toSet()

    val copyAudioCodecs: Set<String>
        get() = config.getList(keys.COPY_AUDIO_CODECS).toSet()
}
