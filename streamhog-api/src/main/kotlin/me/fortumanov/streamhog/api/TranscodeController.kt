package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.api.TranscodeStatusResponse
import me.fortumanov.streamhog.library.service.PlaybackService
import me.fortumanov.streamhog.library.service.TranscodeSessionService
import me.fortumanov.streamhog.network.NetworkUsageFilter
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.core.io.FileSystemResource
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@Tag(name = "transcode")
@RequestMapping("/api/transcode/{sessionId}")
class TranscodeController(
    val transcodeSessionService: TranscodeSessionService,
    val playbackService: PlaybackService,
    val userService: StreamhogUserService,
) {

    @GetMapping("/playlist.m3u8")
    fun getPlaylist(@PathVariable sessionId: UUID, authentication: Authentication): ResponseEntity<FileSystemResource> =
        ResponseEntity.ok()
            .contentType(HLS_PLAYLIST)
            .body(FileSystemResource(findSession(sessionId, authentication).playlist))

    @GetMapping("/{segment}.ts")
    fun getSegment(
        @PathVariable sessionId: UUID,
        @PathVariable segment: Int,
        authentication: Authentication,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<FileSystemResource> {
        val session = findSession(sessionId, authentication)
        httpRequest.setAttribute(NetworkUsageFilter.MEDIA_ITEM_ID, session.decision.mediaItem.id)
        return ResponseEntity.ok()
            .contentType(MPEG_TS)
            .body(FileSystemResource(transcodeSessionService.segment(session, segment)))
    }

    @GetMapping("/status")
    fun getTranscodeStatus(@PathVariable sessionId: UUID, authentication: Authentication): TranscodeStatusResponse =
        playbackService.transcodeStatus(findSession(sessionId, authentication))

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteTranscodeSession(@PathVariable sessionId: UUID, authentication: Authentication) {
        transcodeSessionService.remove(findSession(sessionId, authentication).id)
    }

    private fun findSession(sessionId: UUID, authentication: Authentication) =
        transcodeSessionService.find(sessionId, currentUser(authentication).id)
            ?: throw NotFoundException("Transcode session [$sessionId] not found")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")

    companion object {

        private val HLS_PLAYLIST = MediaType.parseMediaType("application/vnd.apple.mpegurl")
        private val MPEG_TS = MediaType.parseMediaType("video/mp2t")
    }
}
