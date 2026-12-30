package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.external.ExternalImage
import me.fortumanov.streamhog.library.event.EpisodeSavedEvent
import me.fortumanov.streamhog.library.event.MovieSavedEvent
import me.fortumanov.streamhog.library.event.SeasonSavedEvent
import me.fortumanov.streamhog.library.event.TvShowSavedEvent
import org.springframework.cache.annotation.CacheEvict
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.nio.file.Path

@Service
class MetadataRefreshService(
    private val tvShowService: TvShowService,
    private val movieService: MovieService,
    private val tvShowMetadataService: TvShowMetadataService,
    private val movieMetadataService: MovieMetadataService,
    private val metadataProviders: MetadataProviders,
    private val nameParser: NameParser,
    private val eventPublisher: ApplicationEventPublisher,
) {

    @Transactional
    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun refreshTvShow(tvShow: TvShow, options: RefreshOptions) {
        if (!options.shouldFetch) {
            return
        }

        val existingImages = mapOf(
            ImageType.POSTER to tvShow.poster,
            ImageType.BACKDROP to tvShow.backdrop,
            ImageType.THUMBNAIL to tvShow.thumbnail,
            ImageType.LOGO to tvShow.logo,
        )

        val external = metadataProviders.ordered().firstNotNullOfOrNull {
            it.identifyTvShow(tvShow.title, tvShow.releaseDate?.year?.toString(), tvShow.externalIds)
        } ?: return

        val updated = if (options.replaceMetadata) {
            val locked = tvShow.lockedFields
            val title = lockedOr(
                lockedFields = locked,
                field = MetadataField.TITLE,
                current = tvShow.title,
                external = external.title,
            )
            tvShowService.saveTvShow(
                tvShow.copy(
                    title = title,
                    sortTitle = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.SORT_TITLE,
                        current = tvShow.sortTitle,
                        external = nameParser.cleanSortName(title),
                    ),
                    originalTitle = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.ORIGINAL_TITLE,
                        current = tvShow.originalTitle,
                        external = external.originalTitle,
                    ),
                    overview = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.OVERVIEW,
                        current = tvShow.overview,
                        external = external.overview,
                    ),
                    parentalRating = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.PARENTAL_RATING,
                        current = tvShow.parentalRating,
                        external = external.parentalRating,
                    ),
                    releaseDate = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.RELEASE_DATE,
                        current = tvShow.releaseDate,
                        external = external.releaseDate,
                    ),
                    runtime = external.runtime,
                    status = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.STATUS,
                        current = tvShow.status,
                        external = external.status,
                    ),
                    language = external.language,
                    externalIds = tvShow.externalIds + external.externalIds,
                    episodeOrders = external.episodeOrders,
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
        } else if (tvShow.episodeOrders != external.episodeOrders) {
            tvShowService.saveTvShow(tvShow.copy(episodeOrders = external.episodeOrders))
        } else {
            tvShow
        }

        selectImages(external.images, existingImages, options).takeIf { it.isNotEmpty() }?.let {
            eventPublisher.publishEvent(TvShowSavedEvent(updated, it))
        }
    }

    @Transactional
    fun refreshSeason(season: Season, options: RefreshOptions) {
        if (!options.shouldFetch) {
            return
        }

        val external = metadataProviders.ordered().firstNotNullOfOrNull {
            it.findTvSeasonDetails(season.tvShow.externalIds, season.number, season.tvShow.episodeOrder)
        } ?: return

        val updated = if (options.replaceMetadata) {
            tvShowService.saveSeason(
                season.copy(
                    title = lockedOr(
                        lockedFields = season.lockedFields,
                        field = MetadataField.TITLE,
                        current = season.title,
                        external = external.title,
                    ),
                    overview = lockedOr(
                        lockedFields = season.lockedFields,
                        field = MetadataField.OVERVIEW,
                        current = season.overview,
                        external = external.overview,
                    ),
                    releaseDate = lockedOr(
                        lockedFields = season.lockedFields,
                        field = MetadataField.RELEASE_DATE,
                        current = season.releaseDate,
                        external = external.releaseDate,
                    ),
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
        val endNumber = if (options.replaceMetadata) parseEndNumber(episode) else episode.endNumber

        val external = if (options.shouldFetch) {
            metadataProviders.findTvEpisodeDetails(
                externalIds = episode.season.tvShow.externalIds,
                seasonNumber = episode.season.number,
                episodeNumbers = episode.number..(endNumber ?: episode.number),
                episodeOrder = episode.season.tvShow.episodeOrder,
            )
        } else {
            null
        }

        val updated = if (external != null && options.replaceMetadata) {
            tvShowService.saveEpisode(
                episode.copy(
                    endNumber = endNumber,
                    title = lockedOr(
                        lockedFields = episode.lockedFields,
                        field = MetadataField.TITLE,
                        current = episode.title,
                        external = external.title,
                    ),
                    overview = lockedOr(
                        lockedFields = episode.lockedFields,
                        field = MetadataField.OVERVIEW,
                        current = episode.overview,
                        external = external.overview,
                    ),
                    releaseDate = lockedOr(
                        lockedFields = episode.lockedFields,
                        field = MetadataField.RELEASE_DATE,
                        current = episode.releaseDate,
                        external = external.releaseDate,
                    ),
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

        val image = external?.image?.takeIf { options.replaceImages || episode.image == null }
        eventPublisher.publishEvent(EpisodeSavedEvent(updated, image))
    }

    private fun parseEndNumber(episode: Episode): Int? {
        val parsed = runCatching {
            nameParser.parseSeasonAndEpisode(Path.of(episode.season.tvShow.path), Path.of(episode.mediaItem.path))
        }.getOrNull()
        return if (parsed != null && parsed.season == episode.season.number && parsed.episode == episode.number) {
            parsed.endEpisode
        } else {
            episode.endNumber
        }
    }

    @Transactional
    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun refreshMovie(movie: Movie, options: RefreshOptions) {
        val existingImages = mapOf(
            ImageType.POSTER to movie.poster,
            ImageType.BACKDROP to movie.backdrop,
            ImageType.THUMBNAIL to movie.thumbnail,
            ImageType.LOGO to movie.logo,
        )

        val external = if (options.shouldFetch) {
            metadataProviders.ordered().firstNotNullOfOrNull {
                it.identifyMovie(movie.title, movie.releaseDate?.year?.toString(), movie.externalIds)
            }
        } else {
            null
        }

        val updated = if (external != null && options.replaceMetadata) {
            val locked = movie.lockedFields
            val title = lockedOr(
                lockedFields = locked,
                field = MetadataField.TITLE,
                current = movie.title,
                external = external.title,
            )
            movieService.saveMovie(
                movie.copy(
                    title = title,
                    sortTitle = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.SORT_TITLE,
                        current = movie.sortTitle,
                        external = nameParser.cleanSortName(title),
                    ),
                    originalTitle = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.ORIGINAL_TITLE,
                        current = movie.originalTitle,
                        external = external.originalTitle,
                    ),
                    overview = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.OVERVIEW,
                        current = movie.overview,
                        external = external.overview,
                    ),
                    parentalRating = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.PARENTAL_RATING,
                        current = movie.parentalRating,
                        external = external.parentalRating,
                    ),
                    releaseDate = lockedOr(
                        lockedFields = locked,
                        field = MetadataField.RELEASE_DATE,
                        current = movie.releaseDate,
                        external = external.releaseDate,
                    ),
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

        val images = external?.let { selectImages(it.images, existingImages, options) }?.takeIf { it.isNotEmpty() }
        eventPublisher.publishEvent(MovieSavedEvent(updated, images))
    }

    private fun <T> lockedOr(lockedFields: Set<MetadataField>, field: MetadataField, current: T, external: T): T =
        if (field in lockedFields) current else external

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
