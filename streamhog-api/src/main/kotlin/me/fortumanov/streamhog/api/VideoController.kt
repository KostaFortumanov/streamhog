package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.VideoMediaItemInfoResponse
import me.fortumanov.streamhog.library.service.MediaItemService
import me.fortumanov.streamhog.library.service.WatchHistoryService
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
    val watchHistoryService: WatchHistoryService,
    val userService: StreamhogUserService,
) {

    @GetMapping("/{mediaItemId}")
    fun getMediaItemInfo(
        @PathVariable mediaItemId: Long,
        authentication: Authentication,
    ): VideoMediaItemInfoResponse =
        mediaItemService.findVideoMediaItemInfo(mediaItemId, currentUser(authentication))
            ?: throw NotFoundException("Video with id [$mediaItemId] not found")

    @PostMapping("/{mediaItemId}/progress")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun reportProgress(
        @PathVariable mediaItemId: Long,
        @RequestBody request: WatchProgressRequest,
        authentication: Authentication,
    ): Unit = watchHistoryService.reportProgress(
        mediaItem = findMediaItem(mediaItemId),
        user = currentUser(authentication),
        playbackPositionMillis = request.playbackPositionMillis,
    )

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

    private fun findMediaItem(id: Long) =
        mediaItemService.findMediaItemById(id)
            ?: throw NotFoundException("Media with id [$id] not found")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
