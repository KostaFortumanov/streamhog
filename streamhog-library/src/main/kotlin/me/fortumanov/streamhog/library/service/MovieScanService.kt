package me.fortumanov.streamhog.library.service

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.Movie
import me.fortumanov.streamhog.library.event.MovieSavedEvent
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import java.nio.file.Path

@Service
class MovieScanService(
    private val movieService: MovieService,
    private val movieMetadataService: MovieMetadataService,
    private val videoMetadataProviders: List<VideoMetadataProvider>,
    private val filenameParser: FilenameParser,
    private val mediaItemService: MediaItemService,
    private val eventPublisher: ApplicationEventPublisher,
) {

    @Transactional
    fun scanMovie(moviePath: Path, library: Library) {
        val mediaItem = mediaItemService.scanAndSaveMediaItem(moviePath, library)
        if (mediaItem != null) {
            val parsed = filenameParser.parseNameAndYear(moviePath, library.paths)
            val externalMovie = videoMetadataProviders.firstNotNullOfOrNull { provider ->
                provider.identifyMovie(title = parsed.title, year = parsed.year, externalIds = emptyMap())
            }

            movieService.saveMovie(
                Movie(
                    id = 0L,
                    title = externalMovie?.title ?: parsed.title,
                    originalTitle = externalMovie?.originalTitle,
                    overview = externalMovie?.overview,
                    releaseDate = externalMovie?.releaseDate,
                    parentalRating = externalMovie?.parentalRating,
                    runtime = externalMovie?.runtime,
                    language = externalMovie?.language,
                    mediaItem = mediaItem,
                    externalIds = externalMovie?.externalIds ?: emptyMap(),
                )
            ).also {
                eventPublisher.publishEvent(MovieSavedEvent(it, externalMovie?.images))
                movieMetadataService.importMovieRelatedItems(
                    movie = it,
                    externalGenres = externalMovie?.genres ?: emptyList(),
                    externalKeywords = externalMovie?.keywords ?: emptyList(),
                    externalPeople = externalMovie?.people ?: emptyList(),
                    externalRatings = externalMovie?.ratings ?: emptyList(),
                )
            }
        }
    }
}
