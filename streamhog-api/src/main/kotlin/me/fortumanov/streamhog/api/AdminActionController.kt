package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.ActionTarget
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.IdentifyQuery
import me.fortumanov.streamhog.library.domain.ImageOwner
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.RefreshOptions
import me.fortumanov.streamhog.library.domain.api.IdentifyCandidateResponse
import me.fortumanov.streamhog.library.domain.api.ImageCandidateResponse
import me.fortumanov.streamhog.library.domain.api.ItemMetadataResponse
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import me.fortumanov.streamhog.library.service.*
import me.fortumanov.streamhog.requests.IdentifyRequest
import me.fortumanov.streamhog.requests.ImageUrlRequest
import me.fortumanov.streamhog.requests.ItemMetadataRequest
import me.fortumanov.streamhog.requests.RefreshRequest
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

@RestController
@Tag(name = "admin-actions")
@RequestMapping("/api/admin")
class AdminActionController(
    private val libraryService: LibraryService,
    private val tvShowService: TvShowService,
    private val mediaItemService: MediaItemService,
    private val libraryRefreshService: LibraryRefreshService,
    private val imageManagementService: ImageManagementService,
    private val movieService: MovieService,
    private val metadataEditService: MetadataEditService,
    private val metadataIdentifyService: MetadataIdentifyService,
    private val libraryAccessService: LibraryAccessService,
    private val userService: StreamhogUserService,
) {

    @PostMapping("/{target}/{id}/refresh")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun refresh(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @RequestBody request: RefreshRequest,
        authentication: Authentication,
    ) {
        requireAccess(target, id, authentication)
        val options = RefreshOptions(replaceMetadata = request.replaceMetadata, replaceImages = request.replaceImages)
        when (target) {
            ActionTarget.LIBRARY -> libraryRefreshService.refreshLibrary(
                libraryService.findLibraryById(id) ?: throw NotFoundException("Library with id $id not found"),
                options,
            )

            ActionTarget.TV_SHOW -> libraryRefreshService.refreshTvShow(
                tvShowService.findTvShowById(id) ?: throw NotFoundException("Tv show with id $id not found"),
                options,
            )

            ActionTarget.SEASON -> libraryRefreshService.refreshSeason(
                tvShowService.findSeasonById(id) ?: throw NotFoundException("Season with id $id not found"),
                options,
            )

            ActionTarget.MEDIA_ITEM -> libraryRefreshService.refreshMediaItem(
                mediaItemService.findMediaItemById(id) ?: throw NotFoundException("Media with id [$id] not found"),
                options,
            )
        }
    }

    @GetMapping("/{target}/{id}/metadata")
    fun findMetadata(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        authentication: Authentication,
    ): ItemMetadataResponse {
        requireAccess(target, id, authentication)
        return when (target) {
            ActionTarget.LIBRARY -> throw IllegalArgumentException("Libraries have no editable metadata")
            ActionTarget.TV_SHOW -> metadataEditService.tvShowMetadata(findTvShow(id))
            ActionTarget.SEASON -> metadataEditService.seasonMetadata(findSeason(id))
            ActionTarget.MEDIA_ITEM -> movieService.findMovieByMediaItemId(id)?.let(metadataEditService::movieMetadata)
                ?: metadataEditService.episodeMetadata(findEpisode(id))
        }
    }

    @PutMapping("/{target}/{id}/metadata")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateMetadata(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @Valid @RequestBody request: ItemMetadataRequest,
        authentication: Authentication,
    ) {
        requireAccess(target, id, authentication)
        val update = request.toMetadataUpdate()
        when (target) {
            ActionTarget.LIBRARY -> throw IllegalArgumentException("Libraries have no editable metadata")
            ActionTarget.TV_SHOW -> metadataEditService.updateTvShow(findTvShow(id), update)
            ActionTarget.SEASON -> metadataEditService.updateSeason(findSeason(id), update)

            ActionTarget.MEDIA_ITEM -> {
                val movie = movieService.findMovieByMediaItemId(id)
                if (movie != null) {
                    metadataEditService.updateMovie(movie, update)
                } else {
                    metadataEditService.updateEpisode(findEpisode(id), update)
                }
            }
        }
    }

    @GetMapping("/{target}/{id}/identify")
    fun findIdentifyCandidates(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @RequestParam title: String?,
        @RequestParam year: Int?,
        @RequestParam tmdbId: String?,
        @RequestParam imdbId: String?,
        authentication: Authentication,
    ): List<IdentifyCandidateResponse> {
        requireAccess(target, id, authentication)
        val query = IdentifyQuery(
            title = title,
            year = year?.toString(),
            externalIds = externalIds(tmdbId, imdbId),
        )
        return when (target) {
            ActionTarget.TV_SHOW -> findTvShow(id).let { metadataIdentifyService.findTvShowCandidates(query) }
            ActionTarget.MEDIA_ITEM -> findMovie(id).let { metadataIdentifyService.findMovieCandidates(query) }
            else -> throw IllegalArgumentException("Only movies and tv shows can be identified")
        }
    }

    @PostMapping("/{target}/{id}/identify")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun identify(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @RequestBody request: IdentifyRequest,
        authentication: Authentication,
    ) {
        requireAccess(target, id, authentication)
        val externalIds = externalIds(request.tmdbId, request.imdbId)
        when (target) {
            ActionTarget.TV_SHOW -> metadataIdentifyService.identifyTvShow(findTvShow(id), externalIds)
            ActionTarget.MEDIA_ITEM -> metadataIdentifyService.identifyMovie(findMovie(id), externalIds)
            else -> throw IllegalArgumentException("Only movies and tv shows can be identified")
        }
    }

    @GetMapping("/{target}/{id}/images")
    fun findImageCandidates(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @RequestParam type: ImageType,
        authentication: Authentication,
    ): List<ImageCandidateResponse> = imageManagementService.findCandidates(findImageOwner(target, id, authentication), type)

    @PutMapping("/{target}/{id}/images/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun setImage(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @PathVariable type: ImageType,
        @RequestBody request: ImageUrlRequest,
        authentication: Authentication,
    ) = imageManagementService.setImageFromUrl(findImageOwner(target, id, authentication), type, request.url)

    @PostMapping("/{target}/{id}/images/{type}/upload", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun uploadImage(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @PathVariable type: ImageType,
        @RequestPart("file") file: MultipartFile,
        authentication: Authentication,
    ) = imageManagementService.uploadImage(findImageOwner(target, id, authentication), type, file.bytes, file.contentType)

    @DeleteMapping("/{target}/{id}/images/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun removeImage(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @PathVariable type: ImageType,
        authentication: Authentication,
    ) = imageManagementService.removeCustomImage(findImageOwner(target, id, authentication), type)

    private fun externalIds(tmdbId: String?, imdbId: String?): ExternalIds = listOfNotNull(
        tmdbId?.takeIf { it.isNotBlank() }?.let { ExternalIdType.TMDB to it },
        imdbId?.takeIf { it.isNotBlank() }?.let { ExternalIdType.IMDB to it },
    ).toMap()

    private fun requireAccess(target: ActionTarget, id: Long, authentication: Authentication) {
        val user = userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
        if (!libraryAccessService.canAccess(user, target, id)) throw notFound(target, id)
    }

    private fun findImageOwner(target: ActionTarget, id: Long, authentication: Authentication): ImageOwner {
        requireAccess(target, id, authentication)
        return imageManagementService.findImageOwner(target, id) ?: throw notFound(target, id)
    }

    private fun notFound(target: ActionTarget, id: Long) =
        NotFoundException("No ${target.name.lowercase()} with id $id found")

    private fun findTvShow(id: Long) =
        tvShowService.findTvShowById(id) ?: throw NotFoundException("Tv show with id $id not found")

    private fun findMovie(mediaItemId: Long) =
        movieService.findMovieByMediaItemId(mediaItemId)
            ?: throw NotFoundException("Movie with media id [$mediaItemId] not found")

    private fun findSeason(id: Long) =
        tvShowService.findSeasonById(id) ?: throw NotFoundException("Season with id $id not found")

    private fun findEpisode(mediaItemId: Long) =
        tvShowService.findEpisodeByMediaItemId(mediaItemId)
            ?: throw NotFoundException("Media with id [$mediaItemId] not found")
}
