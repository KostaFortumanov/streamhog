package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.ActionTarget
import me.fortumanov.streamhog.library.service.LibraryAccessService
import me.fortumanov.streamhog.library.service.MediaItemService
import me.fortumanov.streamhog.library.service.TvShowService
import me.fortumanov.streamhog.library.service.WatchHistoryService
import me.fortumanov.streamhog.requests.WatchedRequest
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "actions")
@RequestMapping("/api/actions")
class ItemActionController(
    private val tvShowService: TvShowService,
    private val mediaItemService: MediaItemService,
    private val watchHistoryService: WatchHistoryService,
    private val userService: StreamhogUserService,
    private val libraryAccessService: LibraryAccessService,
) {

    @PutMapping("/{target}/{id}/watched")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun setWatched(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @RequestBody request: WatchedRequest,
        authentication: Authentication,
    ) {
        val user = currentUser(authentication)
        if (!libraryAccessService.canAccess(user, target, id)) {
            throw NotFoundException("No ${target.name.lowercase()} with id $id found")
        }

        val mediaItemIds = when (target) {
            ActionTarget.LIBRARY -> throw IllegalArgumentException("Libraries can't be marked as watched")

            ActionTarget.TV_SHOW -> {
                tvShowService.findTvShowById(id) ?: throw NotFoundException("Tv show with id $id not found")
                tvShowService.findMediaItemIdsByTvShowId(id)
            }

            ActionTarget.SEASON -> {
                tvShowService.findSeasonById(id) ?: throw NotFoundException("Season with id $id not found")
                tvShowService.findMediaItemIdsBySeasonId(id)
            }

            ActionTarget.MEDIA_ITEM -> listOf(findMediaItem(id).id)
        }

        watchHistoryService.setWatched(mediaItemIds, user, request.watched)
    }

    private fun findMediaItem(id: Long) =
        mediaItemService.findMediaItemById(id)
            ?: throw NotFoundException("Media with id [$id] not found")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
