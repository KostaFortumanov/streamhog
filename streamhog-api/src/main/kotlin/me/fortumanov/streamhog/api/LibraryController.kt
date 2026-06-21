package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.library.domain.api.LibraryItemResponse
import me.fortumanov.streamhog.library.domain.api.RecentlyAddedSectionResponse
import me.fortumanov.streamhog.library.service.ImageUrlService
import me.fortumanov.streamhog.library.service.LibraryService
import me.fortumanov.streamhog.responses.LibraryResponse
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "library")
@RequestMapping("/api/library")
class LibraryController(
    private val libraryService: LibraryService,
    private val imageUrlService: ImageUrlService,
    private val userService: StreamhogUserService,
) {

    @GetMapping
    fun findAll(): List<LibraryResponse> = libraryService.findAllLibraries().map {
        LibraryResponse(
            id = it.id,
            title = it.title,
            slug = it.slug,
            type = it.type,
            imageUrl = imageUrlService.libraryImageUrl(it)
        )
    }

    @GetMapping("/featured")
    fun findFeaturedItems(authentication: Authentication): List<LibraryItemResponse> =
        libraryService.findFeaturedItems(currentUser(authentication))

    @GetMapping("/recently_added")
    fun findRecentlyAdded(authentication: Authentication): List<RecentlyAddedSectionResponse> =
        libraryService.findRecentlyAdded(currentUser(authentication))

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
