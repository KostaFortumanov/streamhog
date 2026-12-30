package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.service.*
import me.fortumanov.streamhog.requests.ImageSizeRequest
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.core.io.ByteArrayResource
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.time.Duration
import javax.imageio.ImageIO

@RestController
@Tag(name = "image")
@RequestMapping("/api/image")
class ImageController(
    private val libraryService: LibraryService,
    private val movieService: MovieService,
    private val tvShowService: TvShowService,
    private val peopleService: PeopleService,
    private val libraryAccessService: LibraryAccessService,
    private val userService: StreamhogUserService,
) {

    val logger = loggerFor<ImageController>()

    @GetMapping("/library/{libraryId}")
    fun getLibraryImage(
        @PathVariable libraryId: Long,
        @Valid request: ImageSizeRequest,
        authentication: Authentication,
    ): ResponseEntity<Resource> {
        val user = currentUser(authentication)
        val library = libraryService.findLibraryById(libraryId)
            ?.takeIf { libraryAccessService.canAccessLibrary(user, it.id) }
            ?: throw NotFoundException("Library with id $libraryId not found")

        val image = libraryAccessService.accessibleImage(user, library)
            ?: throw NotFoundException("No image for library $libraryId")

        return imageResponse(image, request)
    }

    @GetMapping("/movie/{movieId}/{type}")
    fun getMovieImage(
        @PathVariable movieId: Long,
        @PathVariable type: ImageType,
        @Valid request: ImageSizeRequest,
        authentication: Authentication,
    ): ResponseEntity<Resource> {
        val (poster, backdrop, thumbnail, logo) = movieService.findMovieById(movieId)
            ?.takeIf { libraryAccessService.canAccessMediaItem(currentUser(authentication), it.mediaItem.id) }
            ?: throw NotFoundException("Movie with id $movieId not found")

        val image = when (type) {
            ImageType.POSTER -> poster
            ImageType.BACKDROP -> backdrop
            ImageType.THUMBNAIL -> thumbnail
            ImageType.LOGO -> logo
        } ?: throw NotFoundException("No image for movie $movieId and type $type")

        return imageResponse(image, request)
    }

    @GetMapping("/tv/{tvShowId}/{type}")
    fun getTvShowImage(
        @PathVariable tvShowId: Long,
        @PathVariable type: ImageType,
        @Valid request: ImageSizeRequest,
        authentication: Authentication,
    ): ResponseEntity<Resource> {
        val (poster, backdrop, thumbnail, logo) = tvShowService.findTvShowById(tvShowId)
            ?.takeIf { libraryAccessService.canAccessTvShow(currentUser(authentication), it.id) }
            ?: throw NotFoundException("TV show with id $tvShowId not found")

        val image = when (type) {
            ImageType.POSTER -> poster
            ImageType.BACKDROP -> backdrop
            ImageType.THUMBNAIL -> thumbnail
            ImageType.LOGO -> logo
        } ?: throw NotFoundException("No image for TV show $tvShowId and type $type")

        return imageResponse(image, request)
    }

    @GetMapping("/season/{seasonId}")
    fun getTvSeasonImage(
        @PathVariable seasonId: Long,
        @Valid request: ImageSizeRequest,
        authentication: Authentication,
    ): ResponseEntity<Resource> {
        val season = tvShowService.findSeasonById(seasonId)
            ?.takeIf { libraryAccessService.canAccessSeason(currentUser(authentication), it.id) }
            ?: throw NotFoundException("Season with id $seasonId not found")

        val image = season.image
            ?: throw NotFoundException("No image for season $seasonId")

        return imageResponse(image, request)
    }

    @GetMapping("/episode/{episodeId}")
    fun getTvEpisodeImage(
        @PathVariable episodeId: Long,
        @Valid request: ImageSizeRequest,
        authentication: Authentication,
    ): ResponseEntity<Resource> {
        val episode = tvShowService.findEpisodeById(episodeId)
            ?.takeIf { libraryAccessService.canAccessMediaItem(currentUser(authentication), it.mediaItem.id) }
            ?: throw NotFoundException("Episode with id $episodeId not found")

        val image = episode.image
            ?: throw NotFoundException("No image for episode $episodeId")

        return imageResponse(image, request)
    }

    @GetMapping("/person/{personId}")
    fun getPersonImage(@PathVariable personId: Long, @Valid request: ImageSizeRequest): ResponseEntity<Resource> {
        val person = peopleService.findPersonById(personId)
            ?: throw NotFoundException("Person with id $personId not found")

        val image = person.image
            ?: throw NotFoundException("No image for person $personId")

        return imageResponse(image, request)
    }

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")

    private fun imageResponse(image: Image, request: ImageSizeRequest): ResponseEntity<Resource> {
        val file = File(image.path)
        if (!file.exists() || !file.canRead()) {
            throw NotFoundException("Image path not found")
        }

        val contentType = Files.probeContentType(file.toPath()) ?: MediaType.APPLICATION_OCTET_STREAM_VALUE

        val resource = tryResizeImage(image, file, contentType, request.width, request.height)
            ?: FileSystemResource(file)

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(contentType))
            .cacheControl(CacheControl.maxAge(Duration.ofDays(365)))
            .body(resource)
    }

    private fun tryResizeImage(
        image: Image,
        file: File,
        contentType: String,
        width: Int?,
        height: Int?,
    ): ByteArrayResource? = try {
        val [targetWidth, targetHeight] = imageTargetSize(image, width, height)

        if (targetWidth >= image.width && targetHeight >= image.height) {
            null
        } else {
            val originalImage = ImageIO.read(file)

            val type = if (contentType.contains("png")) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB
            val resizedImage = BufferedImage(targetWidth, targetHeight, type)

            val g2d = resizedImage.createGraphics()
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

            g2d.drawImage(originalImage, 0, 0, targetWidth, targetHeight, null)
            g2d.dispose()

            ByteArrayResource(ByteArrayOutputStream().use {
                val format = contentType.substringAfter("/")
                ImageIO.write(resizedImage, format, it)
                it.toByteArray()
            })
        }
    } catch (e: Exception) {
        logger.error("Resize image [{}] failed with error [{}]", image.path, e.message, e)
        null
    }

    private fun imageTargetSize(image: Image, width: Int?, height: Int?): Pair<Int, Int> = when {
        width != null -> {
            val ratio = width.toDouble() / image.width
            width to (image.height * ratio).toInt()
        }

        height != null -> {
            val ratio = height.toDouble() / image.height
            (image.width * ratio).toInt() to height
        }

        else -> image.width to image.height
    }
}
