package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.api.DirectoryListingResponse
import me.fortumanov.streamhog.library.service.FileSystemService
import me.fortumanov.streamhog.library.service.ImageUrlService
import me.fortumanov.streamhog.library.service.LibraryDeletionService
import me.fortumanov.streamhog.library.service.LibraryService
import me.fortumanov.streamhog.requests.LibraryOrderRequest
import me.fortumanov.streamhog.requests.LibraryRequest
import me.fortumanov.streamhog.responses.LibrarySettingsResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "admin-libraries")
@RequestMapping("/api/admin")
class AdminLibraryController(
    private val libraryService: LibraryService,
    private val libraryDeletionService: LibraryDeletionService,
    private val fileSystemService: FileSystemService,
    private val imageUrlService: ImageUrlService,
) {

    @GetMapping("/libraries")
    fun findLibraries(): List<LibrarySettingsResponse> = libraryService.findAllLibraries().map(::toResponse)

    @PostMapping("/libraries")
    fun createLibrary(@RequestBody request: LibraryRequest): LibrarySettingsResponse =
        toResponse(libraryService.createLibrary(request.title, request.type, request.paths))

    @PutMapping("/libraries/{id}")
    fun updateLibrary(@PathVariable id: Long, @RequestBody request: LibraryRequest): LibrarySettingsResponse =
        toResponse(libraryService.updateLibrary(findLibrary(id), request.title, request.paths))

    @DeleteMapping("/libraries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteLibrary(@PathVariable id: Long) = libraryDeletionService.delete(findLibrary(id))

    @PutMapping("/libraries/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun reorderLibraries(@RequestBody request: LibraryOrderRequest) = libraryService.reorderLibraries(request.ids)

    @GetMapping("/directories")
    fun listDirectories(@RequestParam(required = false) path: String?): DirectoryListingResponse =
        fileSystemService.listDirectories(path)

    private fun findLibrary(id: Long): Library =
        libraryService.findLibraryById(id) ?: throw NotFoundException("Library with id $id not found")

    private fun toResponse(library: Library) = LibrarySettingsResponse(
        id = library.id,
        title = library.title,
        slug = library.slug,
        type = library.type,
        paths = library.paths,
        imageUrl = imageUrlService.libraryImageUrl(library),
        dateLastRefreshed = library.dateLastRefreshed,
    )
}
