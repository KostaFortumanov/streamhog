package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.progress
import me.fortumanov.streamhog.configuration.service.PlaybackConfiguration
import me.fortumanov.streamhog.library.domain.RecentWatch
import me.fortumanov.streamhog.library.domain.StatisticsPeriod
import me.fortumanov.streamhog.library.domain.VideoMediaItemInfoView
import me.fortumanov.streamhog.library.domain.api.*
import me.fortumanov.streamhog.library.domain.playback.ActivePlayback
import me.fortumanov.streamhog.library.domain.playback.PlaybackState
import me.fortumanov.streamhog.library.repository.VideoMediaItemInfoViewRepository
import me.fortumanov.streamhog.library.repository.WatchHistoryRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.*

@Service
class ActivityService(
    private val playbackActivityService: PlaybackActivityService,
    private val mediaItemService: MediaItemService,
    private val transcodeSessionService: TranscodeSessionService,
    private val videoMediaItemInfoViewRepository: VideoMediaItemInfoViewRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val imageUrlService: ImageUrlService,
    private val mapper: Mapper,
    private val playbackConfiguration: PlaybackConfiguration,
) {

    private val maxPageSize = 100

    fun findActive(): List<ActivePlaybackResponse> {
        val active = playbackActivityService.findActive()
        if (active.isEmpty()) {
            return emptyList()
        }
        val media = videoMediaItemInfoViewRepository.findAllById(active.map { it.key.mediaItemId }.distinct())
            .associateBy { it.id }
        val streamLabels = mediaItemService.findStreamLabels(
            active.flatMap { (val audioStreamId, val subtitleStreamId) ->
                listOfNotNull(audioStreamId, subtitleStreamId)
            }.distinct(),
        )

        return active.mapNotNull { playback ->
            media[playback.key.mediaItemId]?.let { toActivePlaybackResponse(playback, it, streamLabels) }
        }
    }

    fun stopPlayback(sessionId: Long) {
        playbackActivityService.removeSession(sessionId)
            .mapNotNull { it.playback?.sessionId }
            .forEach { transcodeSessionService.remove(UUID.fromString(it)) }
    }

    fun findRecentlyWatched(
        userId: Long?,
        period: StatisticsPeriod,
        page: Int,
        pageSize: Int,
    ): RecentWatchPageResponse {
        val found = watchHistoryRepository.findRecentlyWatched(
            userId,
            period.firstDay(LocalDate.now()).atStartOfDay(),
            PageRequest.of(page, pageSize.coerceAtMost(maxPageSize)),
        )
        return RecentWatchPageResponse(
            items = found.content.map(::toRecentWatchResponse),
            page = found.number,
            pageSize = found.size,
            totalItems = found.totalElements,
        )
    }

    private fun toRecentWatchResponse(watch: RecentWatch) = RecentWatchResponse(
        id = watch.id,
        username = watch.username,
        media = toActivityMediaResponse(watch.media),
        progressPercentage = progress(watch.media.durationMillis, watch.positionMillis, watch.continueWatching),
        watched = watch.watched,
        lastPlayed = watch.lastPlayed,
    )

    private fun toActivePlaybackResponse(
        active: ActivePlayback,
        media: VideoMediaItemInfoView,
        streamLabels: Map<Long, String>,
    ) = ActivePlaybackResponse(
        id = active.key.id,
        sessionId = active.key.sessionId,
        username = active.username,
        deviceName = active.deviceName,
        media = toActivityMediaResponse(media),
        state = active.state,
        positionMillis = currentPosition(active, media.durationMillis),
        startedAt = active.startedAt,
        audioTrack = active.audioStreamId?.let(streamLabels::get),
        subtitleTrack = active.subtitleStreamId?.let(streamLabels::get),
        playback = active.playback,
        transcode = active.playback?.sessionId?.let(::findTranscode),
    )

    private fun findTranscode(sessionId: String): ActiveTranscodeResponse? =
        transcodeSessionService.peek(UUID.fromString(sessionId))?.job?.let { job ->
            ActiveTranscodeResponse(
                running = job.running,
                finished = job.exitCode == 0,
                positionMillis = (job.positionSeconds() * 1000).toLong(),
                speed = job.speed(),
                fps = job.progress()?.fps,
            )
        }

    private fun currentPosition(active: ActivePlayback, durationMillis: Long): Long {
        val sinceReport = if (active.state == PlaybackState.PLAYING) {
            Duration.between(active.updatedAt, Instant.now()).toMillis()
                .coerceIn(0, playbackConfiguration.progressReportIntervalSeconds * 1000L)
        } else {
            0
        }
        return (active.positionMillis + sinceReport).coerceAtMost(durationMillis)
    }

    private fun toActivityMediaResponse(media: VideoMediaItemInfoView) = ActivityMediaResponse(
        mediaItemId = media.id,
        title = media.tvShowTitle ?: media.title,
        subtitle = media.tvShowTitle?.let {
            "${media.title} - ${mapper.episodeLabel(media.seasonNumber, media.episodeNumber, media.episodeEndNumber)}"
        },
        imageUrl = imageUrlService.backdropUrl(media),
        durationMillis = media.durationMillis,
    )
}
