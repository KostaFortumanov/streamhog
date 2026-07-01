package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.api.MediaItemDetailsResponse
import me.fortumanov.streamhog.library.service.MediaItemService
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "media")
@RequestMapping("/api/media")
class MediaController(
    private val service: MediaItemService,
    private val userService: StreamhogUserService,
) {

    @GetMapping("/{mediaItemId}/details")
    fun getMediaDetails(@PathVariable mediaItemId: Long, authentication: Authentication): MediaItemDetailsResponse =
        service.findMediaItemDetails(mediaItemId, currentUser(authentication))
            ?: throw NotFoundException("Media with id [$mediaItemId] not found")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
