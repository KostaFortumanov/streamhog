package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ActionTarget
import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.ImageOwner
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.api.ImageCandidateResponse
import me.fortumanov.streamhog.library.domain.external.ExternalImage
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.stereotype.Service
import java.net.URI

@Service
class ImageManagementService(
    private val libraryService: LibraryService,
    private val movieService: MovieService,
    private val tvShowService: TvShowService,
    private val imageDownloadService: ImageDownloadService,
    private val videoMetadataProviders: List<VideoMetadataProvider>,
) {

    private val logger = loggerFor<ImageManagementService>()

    fun findImageOwner(target: ActionTarget, id: Long): ImageOwner? = when (target) {
        ActionTarget.LIBRARY -> libraryService.findLibraryById(id)?.let { ImageOwner.LibraryOwner(it) }
        ActionTarget.TV_SHOW -> tvShowService.findTvShowById(id)?.let { ImageOwner.TvShowOwner(it) }
        ActionTarget.SEASON -> tvShowService.findSeasonById(id)?.let { ImageOwner.SeasonOwner(it) }
        ActionTarget.MEDIA_ITEM -> movieService.findMovieByMediaItemId(id)?.let { ImageOwner.MovieOwner(it) }
            ?: tvShowService.findEpisodeByMediaItemId(id)?.let { ImageOwner.EpisodeOwner(it) }
    }

    fun findCandidates(owner: ImageOwner, type: ImageType): List<ImageCandidateResponse> {
        validateType(owner, type)
        val target = owner.imageTarget ?: return emptyList()
        val [seasonNumber, episodeNumber] = when (owner) {
            is ImageOwner.SeasonOwner -> owner.season.number to null
            is ImageOwner.EpisodeOwner -> owner.episode.season.number to owner.episode.number
            else -> null to null
        }

        return videoMetadataProviders.flatMap { provider ->
            runCatching {
                provider.findImages(target, type, owner.externalIds, seasonNumber, episodeNumber)
            }.getOrElse {
                logger.error("Finding image candidates failed with error [{}]", it.message, it)
                emptyList()
            }
        }.distinctBy { it.url }.map {
            ImageCandidateResponse(
                url = it.url,
                previewUrl = it.previewUrl,
                width = it.width,
                height = it.height,
                language = it.language,
                source = it.source,
            )
        }
    }

    fun setImageFromUrl(owner: ImageOwner, type: ImageType, url: String) {
        validateType(owner, type)
        require(owner.imageTarget != null) { "Only uploaded images are supported" }

        val uri = runCatching { URI.create(url) }.getOrNull()
        val allowedHosts = videoMetadataProviders.flatMap { it.imageHosts() }.toSet()
        require(uri != null && uri.scheme in listOf("http", "https") && uri.host in allowedHosts) {
            "Image url [$url] isn't from a supported provider"
        }

        val image = imageDownloadService.downloadImage(owner.directory, ExternalImage(url = url, type = type))
            ?: throw IllegalStateException("Failed downloading image [$url]")
        assignImage(owner, image)
    }

    fun uploadImage(owner: ImageOwner, type: ImageType, bytes: ByteArray, contentType: String?) {
        validateType(owner, type)
        val extension = requireNotNull(SUPPORTED_UPLOAD_TYPES[contentType]) {
            "Unsupported image type [$contentType]"
        }
        require(bytes.isNotEmpty()) { "Uploaded image is empty" }

        val image = imageDownloadService.saveUploadedImage(owner.directory, bytes, extension, type)
        assignImage(owner, image)
    }

    fun removeCustomImage(owner: ImageOwner, type: ImageType) {
        validateType(owner, type)
        require(owner is ImageOwner.LibraryOwner) { "Only library images can be removed" }
        libraryService.resetLibraryImage(owner.library)
    }

    private fun assignImage(owner: ImageOwner, image: Image) {
        val replaced = owner.ownedImage(image.type)
        when (owner) {
            is ImageOwner.LibraryOwner -> libraryService.updateLibraryImage(owner.library, image)
            is ImageOwner.MovieOwner -> movieService.updateMovieImages(owner.movie, listOf(image))
            is ImageOwner.TvShowOwner -> tvShowService.updateTvShowImages(owner.tvShow, listOf(image))
            is ImageOwner.SeasonOwner -> tvShowService.updateSeasonImage(owner.season, image)
            is ImageOwner.EpisodeOwner -> tvShowService.updateEpisodeImage(owner.episode, image)
        }
        replaced?.let { deleteReplacedImage(it, image) }
    }

    private fun deleteReplacedImage(replaced: Image, replacement: Image) {
        runCatching {
            libraryService.replaceImage(replaced, replacement)
            imageDownloadService.deleteImage(replaced)
        }.onFailure {
            logger.error("Deleting replaced image [{}] failed with error [{}]", replaced.path, it.message, it)
        }
    }

    private fun validateType(owner: ImageOwner, type: ImageType) =
        require(type in owner.allowedTypes) { "Image type [$type] isn't supported for this item" }

    companion object {

        private val SUPPORTED_UPLOAD_TYPES = mapOf(
            "image/jpeg" to "jpg",
            "image/png" to "png",
            "image/webp" to "webp",
        )
    }
}
