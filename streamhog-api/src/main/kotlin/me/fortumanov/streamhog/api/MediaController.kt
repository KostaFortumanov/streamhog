package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.api.MediaItemDetailsResponse
import me.fortumanov.streamhog.library.domain.api.SeasonDetailsResponse
import me.fortumanov.streamhog.library.domain.api.SeasonResponse
import me.fortumanov.streamhog.library.domain.api.TvShowDetailsResponse
import me.fortumanov.streamhog.library.service.LibraryAccessService
import me.fortumanov.streamhog.library.service.MediaItemService
import me.fortumanov.streamhog.library.service.TvShowService
import me.fortumanov.streamhog.security.domain.StreamhogUser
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
    private val tvShowService: TvShowService,
    private val userService: StreamhogUserService,
    private val libraryAccessService: LibraryAccessService,
) {

    @GetMapping("/{mediaItemId}/details")
    fun getMediaDetails(@PathVariable mediaItemId: Long, authentication: Authentication): MediaItemDetailsResponse {
        val user = currentUser(authentication)
        return mediaItemId.takeIf { libraryAccessService.canAccessMediaItem(user, it) }
            ?.let { service.findMediaItemDetails(it, user) }
            ?: throw NotFoundException("Media with id [$mediaItemId] not found")
    }

    @GetMapping("/tv/{tvShowId}")
    fun getTvShowDetails(@PathVariable tvShowId: Long, authentication: Authentication): TvShowDetailsResponse {
        val user = currentUser(authentication)
        val tvShow = findTvShow(tvShowId, user)

        return tvShowService.findTvShowDetails(tvShow, user.id)
    }

    @GetMapping("/tv/{tvShowId}/seasons")
    fun getTvShowSeasons(@PathVariable tvShowId: Long, authentication: Authentication): List<SeasonResponse> {
        val user = currentUser(authentication)
        val tvShow = findTvShow(tvShowId, user)

        return tvShowService.findTvShowSeasons(tvShow, user.id)
    }

    @GetMapping("/tv/{tvShowId}/season/{seasonNumber}")
    fun getSeasonDetails(
        @PathVariable tvShowId: Long,
        @PathVariable seasonNumber: Int,
        authentication: Authentication,
    ): SeasonDetailsResponse {
        val user = currentUser(authentication)
        val tvShow = findTvShow(tvShowId, user)

        return tvShowService.findSeasonDetails(tvShow, seasonNumber, user.id)
            ?: throw NotFoundException("Season $seasonNumber for tv show $tvShowId not found")
    }

    private fun findTvShow(id: Long, user: StreamhogUser) = tvShowService.findTvShowById(id)
        ?.takeIf { libraryAccessService.canAccessTvShow(user, it.id) }
        ?: throw NotFoundException("Tv show with id $id not found")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
