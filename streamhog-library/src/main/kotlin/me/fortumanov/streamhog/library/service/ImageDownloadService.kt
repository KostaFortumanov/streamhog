package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.external.ExternalImage
import me.fortumanov.streamhog.library.event.*
import me.fortumanov.streamhog.library.repository.ImageRepository
import me.fortumanov.streamhog.library.repository.PersonRepository
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.*
import javax.imageio.ImageIO
import kotlin.io.path.absolutePathString

@Service
class ImageDownloadService(
    private val libraryConfiguration: LibraryConfiguration,
    private val imageRepository: ImageRepository,
    private val tvShowService: TvShowService,
    private val movieService: MovieService,
    private val personRepository: PersonRepository,
    private val frameExtractionService: FrameExtractionService,
) {

    private val logger = loggerFor<ImageDownloadService>()

    private val metadataPath: Path
        get() = libraryConfiguration.metadataDirectory

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onMovieSaved(event: MovieSavedEvent) {
        val path = metadataPath.resolve("movies")
        event.externalImages?.mapNotNull { downloadImage(path, it) }?.let { images ->
            movieService.updateMovieImages(event.movie, images)
        }
        extractMissingImages(event.movie.mediaItem) { extractMovieImages(event.movie.id) }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onTvShowSaved(event: TvShowSavedEvent) {
        val path = metadataPath.resolve("tv")
        event.externalImages?.mapNotNull { downloadImage(path, it) }?.let { images ->
            tvShowService.updateTvShowImages(event.tvShow, images)
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onSeasonSaved(event: SeasonSavedEvent) {
        val path = metadataPath.resolve("tv")
        event.externalImage?.let { downloadImage(path, it) }?.let {
            tvShowService.updateSeasonImage(event.season, it)
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onEpisodeSaved(event: EpisodeSavedEvent) {
        val path = metadataPath.resolve("tv")
        event.externalImage?.let { downloadImage(path, it) }?.let {
            tvShowService.updateEpisodeImage(event.episode, it)
        }
        extractMissingImages(event.episode.mediaItem) { extractEpisodeImage(event.episode.id) }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onPeopleSaved(event: PeopleSavedEvent) {
        val path = metadataPath.resolve("people")
        val externalByName = event.externalPeople.associateBy { it.name }

        event.people.forEach { (id, name) ->
            externalByName[name]?.externalImage?.let {
                downloadImage(path, it)
            }?.let {
                personRepository.updateImage(id, it)
            }
        }
    }

    fun downloadImage(directory: String, externalImage: ExternalImage): Image? =
        downloadImage(metadataPath.resolve(directory), externalImage)

    fun saveImage(directory: String, bytes: ByteArray, extension: String, type: ImageType): Image {
        val destination = destinationPath(metadataPath.resolve(directory), type, extension)
        Files.write(destination, bytes)
        val [width, height] = readDimensions(destination)
        return imageRepository.save(
            Image(
                id = 0L,
                path = destination.absolutePathString(),
                type = type,
                width = width,
                height = height,
            )
        )
    }

    private fun extractMissingImages(mediaItem: MediaItem, extract: () -> Unit) {
        if (!libraryConfiguration.extractThumbnails) return

        try {
            extract()
        } catch (e: Exception) {
            logger.error("Extracting images of [{}] failed with error [{}]", mediaItem.path, e.message, e)
        }
    }

    private fun extractMovieImages(movieId: Long) {
        val movie = movieService.findMovieById(movieId) ?: return
        val missingTypes = mapOf(
            ImageType.POSTER to movie.poster,
            ImageType.BACKDROP to movie.backdrop,
            ImageType.THUMBNAIL to movie.thumbnail,
        ).filterValues { it == null }.keys
        if (missingTypes.isEmpty()) return

        val frame = frameExtractionService.extractFrame(movie.mediaItem) ?: return
        val images = missingTypes.map { saveExtractedImage("movies", frame, it) }
        movieService.updateMovieImages(movie, images)
    }

    private fun extractEpisodeImage(episodeId: Long) {
        val episode = tvShowService.findEpisodeById(episodeId) ?: return
        if (episode.image != null) return

        val frame = frameExtractionService.extractFrame(episode.mediaItem) ?: return
        tvShowService.updateEpisodeImage(episode, saveExtractedImage("tv", frame, ImageType.THUMBNAIL))
    }

    private fun saveExtractedImage(directory: String, frame: ByteArray, type: ImageType): Image =
        saveImage(directory, frame, "jpg", type)

    fun deleteImage(image: Image) {
        imageRepository.delete(image)
        Files.deleteIfExists(Path.of(image.path))
    }

    private fun downloadImage(parentPath: Path, externalImage: ExternalImage): Image? = runCatching {
        val destination = destinationPath(parentPath, externalImage)
        URI.create(externalImage.url).toURL().openStream().use {
            Files.copy(it, destination, StandardCopyOption.REPLACE_EXISTING)
        }
        val [width, height] = readDimensions(destination)
        val image = Image(
            id = 0L,
            path = destination.absolutePathString(),
            type = externalImage.type,
            width = width,
            height = height,
        )

        return imageRepository.save(image)
    }.getOrElse {
        logger.error("Failed downloading image [{}] with error [{}]", externalImage, it.message, it)
        null
    }

    private fun readDimensions(path: Path): Pair<Int, Int> = try {
        ImageIO.read(path.toFile())?.let {
            it.width to it.height
        } ?: (0 to 0)
    } catch (e: Exception) {
        logger.warn("Failed reading dimensions of image [{}] with error [{}]", path, e.message, e)
        0 to 0
    }

    private fun destinationPath(parentPath: Path, externalImage: ExternalImage): Path =
        destinationPath(
            parentPath = parentPath,
            type = externalImage.type,
            extension = externalImage.url.substringAfterLast(".").substringBefore("?"),
        )

    private fun destinationPath(parentPath: Path, type: ImageType, extension: String): Path {
        val fileName = "${UUID.randomUUID()}.$extension"
        val path = parentPath.resolve(type.name.lowercase())
        Files.createDirectories(path)
        return path.resolve(fileName)
    }
}