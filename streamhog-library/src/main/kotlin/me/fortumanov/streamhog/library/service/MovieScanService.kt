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
    private val nameParser: NameParser,
    private val mediaItemService: MediaItemService,
    private val eventPublisher: ApplicationEventPublisher,
) {

    @Transactional
    fun scanMovie(moviePath: Path, subtitlePaths: List<Path>, library: Library) {
        val mediaItem = mediaItemService.scanAndSaveMediaItem(moviePath, subtitlePaths, library)
        if (mediaItem != null) {
            val (title, year) = nameParser.parseNameAndYear(moviePath, library.paths)
            val externalMovie = videoMetadataProviders.firstNotNullOfOrNull { provider ->
                provider.identifyMovie(title = title, year = year, externalIds = emptyMap())
            }

            val movieTitle = externalMovie?.title ?: title
            movieService.saveMovie(
                Movie(
                    id = 0L,
                    title = movieTitle,
                    originalTitle = externalMovie?.originalTitle,
                    sortTitle = nameParser.cleanSortName(movieTitle),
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
