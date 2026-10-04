package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.ImageType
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
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onPeopleSaved(event: PeopleSavedEvent) {
        val path = metadataPath.resolve("people")
        val externalByName = event.externalPeople.associateBy { it.name }

        event.people.forEach { person ->
            externalByName[person.name]?.externalImage?.let {
                downloadImage(path, it)
            }?.let {
                personRepository.updateImage(person.id, it)
            }
        }
    }

    fun downloadImage(directory: String, externalImage: ExternalImage): Image? =
        downloadImage(metadataPath.resolve(directory), externalImage)

    fun saveUploadedImage(directory: String, bytes: ByteArray, extension: String, type: ImageType): Image {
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