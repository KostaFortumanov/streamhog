package me.fortumanov.streamhog.library.configuration

import org.springframework.boot.context.properties.ConfigurationProperties
import java.nio.file.Path
import java.time.Duration

@ConfigurationProperties("transcoding")
data class TranscodingProperties(
    val directory: Path = Path.of("./data/transcode"),
    val segmentLengthSeconds: Double = 6.0,
    val idleTimeout: Duration = Duration.ofMinutes(5),
    val restartThreshold: Duration = Duration.ofSeconds(10),
    val segmentTimeout: Duration = Duration.ofSeconds(30),
    val keyframeTimeout: Duration = Duration.ofSeconds(60),
    val maxConcurrentJobs: Int = 2,
    val copyVideoCodecs: Set<String> = setOf("h264"),
    val copyAudioCodecs: Set<String> = setOf("aac", "mp3"),
    val video: TranscodingVideoProperties = TranscodingVideoProperties(),
    val audio: TranscodingAudioProperties = TranscodingAudioProperties(),
)
