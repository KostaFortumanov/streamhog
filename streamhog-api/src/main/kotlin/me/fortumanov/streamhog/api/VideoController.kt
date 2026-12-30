package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import me.fortumanov.streamhog.commons.util.authToken
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.api.MediaCardItemResponse
import me.fortumanov.streamhog.library.domain.api.PlaybackResponse
import me.fortumanov.streamhog.library.domain.api.VideoMediaItemInfoResponse
import me.fortumanov.streamhog.library.domain.playback.PlaybackState
import me.fortumanov.streamhog.library.service.LibraryAccessService
import me.fortumanov.streamhog.library.service.MediaItemService
import me.fortumanov.streamhog.library.service.PlaybackActivityService
import me.fortumanov.streamhog.library.service.PlaybackService
import me.fortumanov.streamhog.library.service.SubtitleService
import me.fortumanov.streamhog.library.service.WatchHistoryService
import me.fortumanov.streamhog.network.NetworkUsageFilter
import me.fortumanov.streamhog.requests.PlaybackRequest
import me.fortumanov.streamhog.requests.WatchProgressRequest
import me.fortumanov.streamhog.security.domain.StreamhogSession
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.service.SessionService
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
    val sessionService: SessionService,
    val playbackActivityService: PlaybackActivityService,
    val libraryAccessService: LibraryAccessService,
) {

    @GetMapping("/{mediaItemId}")
    fun getMediaItemInfo(
        @PathVariable mediaItemId: Long,
        authentication: Authentication,
    ): VideoMediaItemInfoResponse {
        val user = currentUser(authentication)
        requireAccess(mediaItemId, user)
        return mediaItemService.findVideoMediaItemInfo(mediaItemId, user)
            ?: throw NotFoundException("Video with id [$mediaItemId] not found")
    }

    @PostMapping("/{mediaItemId}/playback")
    fun createPlayback(
        @PathVariable mediaItemId: Long,
        @RequestBody request: PlaybackRequest,
        authentication: Authentication,
        httpRequest: HttpServletRequest,
    ): PlaybackResponse {
        val user = currentUser(authentication)
        requireAccess(mediaItemId, user)
        return playbackService.createPlayback(
            mediaItemId = mediaItemId,
            user = user,
            capabilities = request.capabilities,
            audioStreamId = request.audioStreamId,
            subtitleStreamId = request.subtitleStreamId,
            startPositionMillis = request.startPositionMillis,
        )?.also {
            playbackActivityService.started(
                session = currentSession(httpRequest),
                mediaItemId = mediaItemId,
                positionMillis = request.startPositionMillis,
                subtitleStreamId = request.subtitleStreamId,
                playback = it,
            )
        } ?: throw NotFoundException("Media with id [$mediaItemId] not found")
    }

    @GetMapping("/{mediaItemId}/stream")
    fun getVideo(
        @PathVariable mediaItemId: Long,
        authentication: Authentication,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<FileSystemResource> {
        requireAccess(mediaItemId, currentUser(authentication))
        val mediaItemPath = mediaItemService.findMediaItemPathById(mediaItemId)
            ?: throw NotFoundException("Media with id $mediaItemId not found")

        val file = FileSystemResource(File(mediaItemPath))
        httpRequest.setAttribute(NetworkUsageFilter.MEDIA_ITEM_ID, mediaItemId)

        return ResponseEntity.ok()
            .contentType(
                MediaTypeFactory.getMediaType(file)
                    .getOrElse { MediaType.APPLICATION_OCTET_STREAM }
            ).body(file)
    }

    @GetMapping("/subtitle/{subtitleId}")
    fun getSubtitlesText(@PathVariable subtitleId: Long, authentication: Authentication): String? {
        val stream = mediaItemService.findMediaItemStreamByIdAndType(subtitleId, MediaStreamType.SUBTITLE)
            ?.takeIf { libraryAccessService.canAccessMediaItem(currentUser(authentication), it.mediaItem.id) }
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
        httpRequest: HttpServletRequest,
    ) {
        val user = currentUser(authentication)
        requireAccess(mediaItemId, user)
        watchHistoryService.updateWatchProgress(
            mediaItem = findMediaItem(mediaItemId),
            user = user,
            playbackPositionMillis = request.playbackPositionMillis,
            audioId = request.audioId,
            subtitleId = request.subtitleId,
        )
        playbackActivityService.progressed(
            session = currentSession(httpRequest),
            mediaItemId = mediaItemId,
            positionMillis = request.playbackPositionMillis,
            audioStreamId = request.audioId,
            subtitleStreamId = request.subtitleId,
            state = request.state ?: PlaybackState.PLAYING,
        )
    }

    private fun requireAccess(mediaItemId: Long, user: StreamhogUser) {
        if (!libraryAccessService.canAccessMediaItem(user, mediaItemId)) {
            throw NotFoundException("Media with id [$mediaItemId] not found")
        }
    }

    private fun findMediaItem(id: Long) =
        mediaItemService.findMediaItemById(id)
            ?: throw NotFoundException("Media with id [$id] not found")

    private fun currentSession(request: HttpServletRequest): StreamhogSession =
        request.authToken()?.let(sessionService::findSessionByToken)
            ?: throw IllegalStateException("No authenticated session")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
