package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.external.ExternalImage
import me.fortumanov.streamhog.library.domain.external.ExternalPerson
import me.fortumanov.streamhog.library.repository.ImageRepository
import me.fortumanov.streamhog.library.repository.PersonRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.*
import javax.imageio.ImageIO
import kotlin.io.path.absolutePathString

@Service
class ImageDownloadService(
    @Value($$"${directories.metadata}") private val metadataDirectory: String,
    private val imageRepository: ImageRepository,
    private val tvShowService: TvShowService,
    private val movieService: MovieService,
    private val personRepository: PersonRepository,
) {

    private val logger = loggerFor<ImageDownloadService>()

    private val metadataPath = Path.of(metadataDirectory)

    @Async
    fun downloadMovieImages(movie: Movie, externalImages: List<ExternalImage>?) {
        val path = metadataPath.resolve("movies")
        externalImages?.mapNotNull { downloadImage(path, it) }?.let { images ->
            movieService.updateMovieImages(movie, images)
        }
    }

    @Async
    fun downloadTvShowImages(tvShow: TvShow, externalImages: List<ExternalImage>?) {
        val path = metadataPath.resolve("tv")
        externalImages?.mapNotNull { downloadImage(path, it) }?.let { images ->
            tvShowService.updateTvShowImages(tvShow, images)
        }
    }

    @Async
    fun downloadSeasonImage(season: Season, externalImage: ExternalImage?) {
        val path = metadataPath.resolve("tv")
        externalImage?.let { downloadImage(path, it) }?.let {
            tvShowService.updateSeasonImage(season, it)
        }
    }

    @Async
    fun downloadEpisodeImage(episode: Episode, externalImage: ExternalImage?) {
        val path = metadataPath.resolve("tv")
        externalImage?.let { downloadImage(path, it) }?.let {
            tvShowService.updateEpisodeImage(episode, it)
        }
    }

    @Async
    fun downloadPeopleImages(people: List<Person>, externalPeople: List<ExternalPerson>) {
        val path = metadataPath.resolve("people")
        val externalByName = externalPeople.associateBy { it.name }

        people.forEach { person ->
            externalByName[person.name]?.externalImage?.let {
                downloadImage(path, it)
            }?.let {
                personRepository.updateImage(person.id, it)
            }
        }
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

    private fun destinationPath(parentPath: Path, externalImage: ExternalImage): Path {
        val extension = externalImage.url.substringAfterLast(".").substringBefore("?")
        val fileName = "${UUID.randomUUID()}.$extension"
        val path = parentPath.resolve(externalImage.type.name.lowercase())
        Files.createDirectories(path)
        return path.resolve(fileName)
    }
}