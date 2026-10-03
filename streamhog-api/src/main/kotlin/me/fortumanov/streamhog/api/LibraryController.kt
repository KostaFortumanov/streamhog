package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.api.LibraryItemResponse
import me.fortumanov.streamhog.library.domain.api.RecentlyAddedSectionResponse
import me.fortumanov.streamhog.library.service.ImageUrlService
import me.fortumanov.streamhog.library.service.LibraryService
import me.fortumanov.streamhog.requests.LibraryOrderRequest
import me.fortumanov.streamhog.responses.LibraryResponse
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "library")
@RequestMapping("/api/library")
class LibraryController(
    private val libraryService: LibraryService,
    private val imageUrlService: ImageUrlService,
    private val userService: StreamhogUserService,
) {

    @GetMapping
    fun findAll(authentication: Authentication): List<LibraryResponse> =
        libraryService.findLibrariesForUser(currentUser(authentication).id).map {
            LibraryResponse(
                id = it.id,
                title = it.title,
                slug = it.slug,
                type = it.type,
                imageUrl = imageUrlService.libraryImageUrl(it),
                customImage = it.customImage,
            )
        }

    @PutMapping("/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun saveLibraryOrder(@RequestBody request: LibraryOrderRequest, authentication: Authentication) =
        libraryService.saveUserLibraryOrder(currentUser(authentication).id, request.ids)

    @DeleteMapping("/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun resetLibraryOrder(authentication: Authentication) =
        libraryService.resetUserLibraryOrder(currentUser(authentication).id)

    @GetMapping("/featured")
    fun findFeaturedItems(authentication: Authentication): List<LibraryItemResponse> =
        libraryService.findFeaturedItems(currentUser(authentication))

    @GetMapping("/recently_added")
    fun findRecentlyAdded(authentication: Authentication): List<RecentlyAddedSectionResponse> =
        libraryService.findRecentlyAdded(currentUser(authentication))

    @GetMapping("/{slug}/items")
    fun findLibraryItems(@PathVariable slug: String, authentication: Authentication): List<LibraryItemResponse> {
        // TODO pageable and filters
        val library = libraryService.findLibraryBySlug(slug)
            ?: throw NotFoundException("Library with slug $slug not found")
        return libraryService.findLibraryItems(library, currentUser(authentication))
    }

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
