package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component
import java.time.Duration

@Component
class PlaybackConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.Playback

    val shortVideoThreshold: Duration
        get() = Duration.ofMinutes(config.getLong(keys.SHORT_VIDEO_THRESHOLD_MINUTES))

    val minWatched: Duration
        get() = Duration.ofSeconds(config.getLong(keys.MIN_WATCHED_SECONDS))

    val watchThresholdFraction: Double
        get() = config.getDouble(keys.WATCH_THRESHOLD_FRACTION)

    val progressReportIntervalSeconds: Int
        get() = config.getInt(keys.PROGRESS_REPORT_INTERVAL_SECONDS)
}
