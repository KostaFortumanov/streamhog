package me.fortumanov.streamhog.library.task

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.TaskOccurrence
import me.fortumanov.streamhog.library.domain.TaskSchedule
import me.fortumanov.streamhog.library.repository.MediaItemStreamRepository
import me.fortumanov.streamhog.library.service.KeyframeService
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.LocalTime

@Component
class KeyframeExtractionTask(
    private val mediaItemStreamRepository: MediaItemStreamRepository,
    private val keyframeService: KeyframeService,
    private val transcodingConfiguration: TranscodingConfiguration,
) : ScheduledTask {

    private val logger = loggerFor<KeyframeExtractionTask>()

    override val key = "keyframe_extraction"
    override val name = "Keyframe extraction"
    override val description = """
        Extracts keyframes of videos that can be played without re-encoding the video,
        so playback starts without waiting for them
    """.trimIndent()
    override val order = 2
    override val defaultSchedule = TaskSchedule(TaskOccurrence.DAILY, timeOfDay = LocalTime.of(4, 0))

    override fun run(progress: TaskProgress) {
        val codecs = transcodingConfiguration.copyVideoCodecs
        val videoStreams = mediaItemStreamRepository
            .findAllByTypeAndExternalIsFalse(MediaStreamType.VIDEO)
            .groupBy { it.mediaItem.id }
            .values
            .map { streams -> streams.minBy { it.index } }
            .filter { it.codec in codecs && !keyframeService.hasCachedKeyframes(it.mediaItem.id) }

        progress.total = videoStreams.size
        videoStreams.forEach { videoStream ->
            runCatching { keyframeService.findKeyframes(videoStream, Duration.ofSeconds(150)) }.onFailure {
                logger.error(
                    "Extracting keyframes of [{}] failed with error [{}]",
                    videoStream.mediaItem.path,
                    it.message,
                    it
                )
            }
            progress.current++
        }
    }
}
