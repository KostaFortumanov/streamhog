package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.ActionTarget
import me.fortumanov.streamhog.library.domain.ImageOwner
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.RefreshOptions
import me.fortumanov.streamhog.library.domain.api.ImageCandidateResponse
import me.fortumanov.streamhog.library.domain.api.ItemMetadataResponse
import me.fortumanov.streamhog.library.service.*
import me.fortumanov.streamhog.requests.ImageUrlRequest
import me.fortumanov.streamhog.requests.ItemMetadataRequest
import me.fortumanov.streamhog.requests.RefreshRequest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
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
) {

    @PostMapping("/{target}/{id}/refresh")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun refresh(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @RequestBody request: RefreshRequest,
    ) {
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
    fun findMetadata(@PathVariable target: ActionTarget, @PathVariable id: Long): ItemMetadataResponse =
        when (target) {
            ActionTarget.LIBRARY -> throw IllegalArgumentException("Libraries have no editable metadata")
            ActionTarget.TV_SHOW -> metadataEditService.tvShowMetadata(findTvShow(id))
            ActionTarget.SEASON -> metadataEditService.seasonMetadata(findSeason(id))
            ActionTarget.MEDIA_ITEM -> movieService.findMovieByMediaItemId(id)?.let(metadataEditService::movieMetadata)
                ?: metadataEditService.episodeMetadata(findEpisode(id))
        }

    @PutMapping("/{target}/{id}/metadata")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateMetadata(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @Valid @RequestBody request: ItemMetadataRequest,
    ) {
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

    @GetMapping("/{target}/{id}/images")
    fun findImageCandidates(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @RequestParam type: ImageType,
    ): List<ImageCandidateResponse> = imageManagementService.findCandidates(findImageOwner(target, id), type)

    @PutMapping("/{target}/{id}/images/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun setImage(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @PathVariable type: ImageType,
        @RequestBody request: ImageUrlRequest,
    ) = imageManagementService.setImageFromUrl(findImageOwner(target, id), type, request.url)

    @PostMapping("/{target}/{id}/images/{type}/upload", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun uploadImage(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @PathVariable type: ImageType,
        @RequestPart("file") file: MultipartFile,
    ) = imageManagementService.uploadImage(findImageOwner(target, id), type, file.bytes, file.contentType)

    @DeleteMapping("/{target}/{id}/images/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun removeImage(
        @PathVariable target: ActionTarget,
        @PathVariable id: Long,
        @PathVariable type: ImageType,
    ) = imageManagementService.removeCustomImage(findImageOwner(target, id), type)

    private fun findImageOwner(target: ActionTarget, id: Long): ImageOwner =
        imageManagementService.findImageOwner(target, id)
            ?: throw NotFoundException("No ${target.name.lowercase()} with id $id found")

    private fun findTvShow(id: Long) =
        tvShowService.findTvShowById(id) ?: throw NotFoundException("Tv show with id $id not found")

    private fun findSeason(id: Long) =
        tvShowService.findSeasonById(id) ?: throw NotFoundException("Season with id $id not found")

    private fun findEpisode(mediaItemId: Long) =
        tvShowService.findEpisodeByMediaItemId(mediaItemId)
            ?: throw NotFoundException("Media with id [$mediaItemId] not found")
}
