package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.external.ExternalImage
import me.fortumanov.streamhog.library.event.EpisodeSavedEvent
import me.fortumanov.streamhog.library.event.MovieSavedEvent
import me.fortumanov.streamhog.library.event.SeasonSavedEvent
import me.fortumanov.streamhog.library.event.TvShowSavedEvent
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MetadataRefreshService(
    private val tvShowService: TvShowService,
    private val movieService: MovieService,
    private val tvShowMetadataService: TvShowMetadataService,
    private val movieMetadataService: MovieMetadataService,
    private val videoMetadataProviders: List<VideoMetadataProvider>,
    private val nameParser: NameParser,
    private val eventPublisher: ApplicationEventPublisher,
) {

    @Transactional
    fun refreshTvShow(tvShow: TvShow, options: RefreshOptions) {
        val existingImages = mapOf(
            ImageType.POSTER to tvShow.poster,
            ImageType.BACKDROP to tvShow.backdrop,
            ImageType.THUMBNAIL to tvShow.thumbnail,
            ImageType.LOGO to tvShow.logo,
        )
        if (!shouldFetch(options, existingImages.values)) {
            return
        }

        val external = videoMetadataProviders.firstNotNullOfOrNull {
            it.identifyTvShow(tvShow.title, tvShow.releaseDate?.year?.toString(), tvShow.externalIds)
        } ?: return

        val updated = if (options.replaceMetadata) {
            tvShowService.saveTvShow(
                tvShow.copy(
                    title = external.title,
                    sortTitle = nameParser.cleanSortName(external.title),
                    originalTitle = external.originalTitle,
                    overview = external.overview,
                    parentalRating = external.parentalRating,
                    releaseDate = external.releaseDate,
                    runtime = external.runtime,
                    language = external.language,
                    externalIds = tvShow.externalIds + external.externalIds,
                )
            ).also {
                tvShowMetadataService.replaceTvShowRelatedItems(
                    tvShow = it,
                    externalGenres = external.genres,
                    externalKeywords = external.keywords,
                    externalPeople = external.people,
                    externalRatings = external.ratings,
                )
            }
        } else {
            tvShow
        }

        selectImages(external.images, existingImages, options).takeIf { it.isNotEmpty() }?.let {
            eventPublisher.publishEvent(TvShowSavedEvent(updated, it))
        }
    }

    @Transactional
    fun refreshSeason(season: Season, options: RefreshOptions) {
        if (!shouldFetch(options, listOf(season.image))) {
            return
        }

        val external = videoMetadataProviders.firstNotNullOfOrNull {
            it.findTvSeasonDetails(season.tvShow.externalIds, season.number)
        } ?: return

        val updated = if (options.replaceMetadata) {
            tvShowService.saveSeason(
                season.copy(
                    title = external.title,
                    overview = external.overview,
                    releaseDate = external.releaseDate,
                )
            )
        } else {
            season
        }

        external.image?.takeIf { options.replaceImages || season.image == null }?.let {
            eventPublisher.publishEvent(SeasonSavedEvent(updated, it))
        }
    }

    @Transactional
    fun refreshEpisode(episode: Episode, options: RefreshOptions) {
        if (!shouldFetch(options, listOf(episode.image))) {
            return
        }

        val external = videoMetadataProviders.firstNotNullOfOrNull {
            it.findTvEpisodeDetails(episode.season.tvShow.externalIds, episode.season.number, episode.number)
        } ?: return

        val updated = if (options.replaceMetadata) {
            tvShowService.saveEpisode(
                episode.copy(
                    title = external.title,
                    overview = external.overview,
                    releaseDate = external.releaseDate,
                    externalIds = episode.externalIds + external.externalIds,
                )
            ).also {
                tvShowMetadataService.replaceEpisodeRelatedItems(
                    episode = it,
                    externalPeople = external.people,
                    externalRatings = external.ratings,
                )
            }
        } else {
            episode
        }

        external.image?.takeIf { options.replaceImages || episode.image == null }?.let {
            eventPublisher.publishEvent(EpisodeSavedEvent(updated, it))
        }
    }

    @Transactional
    fun refreshMovie(movie: Movie, options: RefreshOptions) {
        val existingImages = mapOf(
            ImageType.POSTER to movie.poster,
            ImageType.BACKDROP to movie.backdrop,
            ImageType.THUMBNAIL to movie.thumbnail,
            ImageType.LOGO to movie.logo,
        )
        if (!shouldFetch(options, existingImages.values)) {
            return
        }

        val external = videoMetadataProviders.firstNotNullOfOrNull {
            it.identifyMovie(movie.title, movie.releaseDate?.year?.toString(), movie.externalIds)
        } ?: return

        val updated = if (options.replaceMetadata) {
            movieService.saveMovie(
                movie.copy(
                    title = external.title,
                    sortTitle = nameParser.cleanSortName(external.title),
                    originalTitle = external.originalTitle,
                    overview = external.overview,
                    parentalRating = external.parentalRating,
                    releaseDate = external.releaseDate,
                    runtime = external.runtime,
                    language = external.language,
                    externalIds = movie.externalIds + external.externalIds,
                )
            ).also {
                movieMetadataService.replaceMovieRelatedItems(
                    movie = it,
                    externalGenres = external.genres,
                    externalKeywords = external.keywords,
                    externalPeople = external.people,
                    externalRatings = external.ratings,
                )
            }
        } else {
            movie
        }

        selectImages(external.images, existingImages, options).takeIf { it.isNotEmpty() }?.let {
            eventPublisher.publishEvent(MovieSavedEvent(updated, it))
        }
    }

    private fun shouldFetch(options: RefreshOptions, existingImages: Collection<Image?>) =
        options.replaceMetadata || options.replaceImages || existingImages.any { it == null }

    private fun selectImages(
        images: List<ExternalImage>,
        existingImages: Map<ImageType, Image?>,
        options: RefreshOptions,
    ): List<ExternalImage> = if (options.replaceImages) {
        images
    } else {
        images.filter { existingImages[it.type] == null }
    }
}
