package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.api.MediaCardItemResponse
import me.fortumanov.streamhog.library.domain.api.PlaybackResponse
import me.fortumanov.streamhog.library.domain.api.VideoMediaItemInfoResponse
import me.fortumanov.streamhog.library.service.MediaItemService
import me.fortumanov.streamhog.library.service.PlaybackService
import me.fortumanov.streamhog.library.service.SubtitleService
import me.fortumanov.streamhog.library.service.WatchHistoryService
import me.fortumanov.streamhog.requests.PlaybackRequest
import me.fortumanov.streamhog.requests.WatchProgressRequest
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.core.io.FileSystemResource
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.MediaTypeFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.io.File
import kotlin.jvm.optionals.getOrElse

@RestController
@Tag(name = "video")
@RequestMapping("/api/video")
class VideoController(
    val mediaItemService: MediaItemService,
    val subtitleService: SubtitleService,
    val watchHistoryService: WatchHistoryService,
    val playbackService: PlaybackService,
    val userService: StreamhogUserService,
) {

    @GetMapping("/{mediaItemId}")
    fun getMediaItemInfo(
        @PathVariable mediaItemId: Long,
        authentication: Authentication,
    ): VideoMediaItemInfoResponse =
        mediaItemService.findVideoMediaItemInfo(mediaItemId, currentUser(authentication))
            ?: throw NotFoundException("Video with id [$mediaItemId] not found")

    @PostMapping("/{mediaItemId}/playback")
    fun createPlayback(
        @PathVariable mediaItemId: Long,
        @RequestBody request: PlaybackRequest,
        authentication: Authentication,
    ): PlaybackResponse = playbackService.createPlayback(
        mediaItemId = mediaItemId,
        user = currentUser(authentication),
        capabilities = request.capabilities,
        audioStreamId = request.audioStreamId,
        subtitleStreamId = request.subtitleStreamId,
        startPositionMillis = request.startPositionMillis,
    ) ?: throw NotFoundException("Media with id [$mediaItemId] not found")

    @GetMapping("/{mediaItemId}/stream")
    fun getVideo(@PathVariable mediaItemId: Long): ResponseEntity<FileSystemResource> {
        val mediaItemPath = mediaItemService.findMediaItemPathById(mediaItemId)
            ?: throw NotFoundException("Media with id $mediaItemId not found")

        val file = FileSystemResource(File(mediaItemPath))

        return ResponseEntity.ok()
            .contentType(
                MediaTypeFactory.getMediaType(file)
                    .getOrElse { MediaType.APPLICATION_OCTET_STREAM }
            ).body(file)
    }

    @GetMapping("/subtitle/{subtitleId}")
    fun getSubtitlesText(@PathVariable subtitleId: Long): String? {
        val stream = mediaItemService.findMediaItemStreamByIdAndType(subtitleId, MediaStreamType.SUBTITLE)
            ?: throw NotFoundException("Subtitle with id $subtitleId not found")

        val isTextSubtitle = stream.codec in setOf("subrip", "webvtt", "ass", "mov_text")
        if (!isTextSubtitle) {
            throw IllegalArgumentException("Requested subtitles aren't supported")
        }

        return subtitleService.getSubtitleText(stream)
    }

    @GetMapping("/continue_watching")
    fun findContinueWatching(authentication: Authentication): List<MediaCardItemResponse> =
        watchHistoryService.findContinueWatching(currentUser(authentication))

    @GetMapping("/next_up")
    fun findNextUp(authentication: Authentication): List<MediaCardItemResponse> =
        watchHistoryService.findNextUp(currentUser(authentication))

    @PostMapping("/{mediaItemId}/watch_progress")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateWatchProgress(
        @PathVariable mediaItemId: Long,
        @RequestBody request: WatchProgressRequest,
        authentication: Authentication,
    ): Unit = watchHistoryService.updateWatchProgress(
        mediaItem = findMediaItem(mediaItemId),
        user = currentUser(authentication),
        playbackPositionMillis = request.playbackPositionMillis,
        audioId = request.audioId,
        subtitleId = request.subtitleId,
    )

    private fun findMediaItem(id: Long) =
        mediaItemService.findMediaItemById(id)
            ?: throw NotFoundException("Media with id [$id] not found")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
