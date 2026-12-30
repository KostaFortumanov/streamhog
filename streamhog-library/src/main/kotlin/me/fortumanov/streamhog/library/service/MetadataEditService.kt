package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.api.ItemMetadataResponse
import org.springframework.cache.annotation.CacheEvict
import org.springframework.stereotype.Service

@Service
class MetadataEditService(
    private val movieService: MovieService,
    private val tvShowService: TvShowService,
    private val nameParser: NameParser,
) {

    private val logger = loggerFor<MetadataEditService>()

    fun movieMetadata(movie: Movie) = with(movie) {
        ItemMetadataResponse(
            fields = MOVIE_FIELDS,
            title = title,
            sortTitle = sortTitle,
            originalTitle = originalTitle,
            overview = overview,
            parentalRating = parentalRating,
            releaseDate = releaseDate,
            status = null,
            lockedFields = lockedFields,
            episodeOrder = null,
            episodeOrders = emptyList(),
        )
    }

    fun tvShowMetadata(tvShow: TvShow) = with(tvShow) {
        ItemMetadataResponse(
            fields = MetadataField.entries.toSet(),
            title = title,
            sortTitle = sortTitle,
            originalTitle = originalTitle,
            overview = overview,
            parentalRating = parentalRating,
            releaseDate = releaseDate,
            status = status,
            lockedFields = lockedFields,
            episodeOrder = episodeOrder,
            episodeOrders = buildList {
                addAll(listOf(EpisodeOrder.AIRED))
                addAll(episodeOrders)
                add(episodeOrder)
            }.distinct(),
        )
    }

    fun seasonMetadata(season: Season) = with(season) {
        ItemMetadataResponse(
            fields = CHILD_FIELDS,
            title = title,
            sortTitle = null,
            originalTitle = null,
            overview = overview,
            parentalRating = null,
            releaseDate = releaseDate,
            status = null,
            lockedFields = lockedFields,
            episodeOrder = null,
            episodeOrders = emptyList(),
        )
    }

    fun episodeMetadata(episode: Episode) = with(episode) {
        ItemMetadataResponse(
            fields = CHILD_FIELDS,
            title = title,
            sortTitle = null,
            originalTitle = null,
            overview = overview,
            parentalRating = null,
            releaseDate = releaseDate,
            status = null,
            lockedFields = lockedFields,
            episodeOrder = null,
            episodeOrders = emptyList(),
        )
    }

    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun updateMovie(movie: Movie, update: MetadataUpdate) {
        logger.info("Updating movie [{}] metadata", movie.title)
        movieService.saveMovie(
            movie.copy(
                title = update.title,
                sortTitle = sortTitle(update),
                originalTitle = update.originalTitle?.ifBlank { null },
                overview = update.overview?.ifBlank { null },
                parentalRating = update.parentalRating,
                releaseDate = update.releaseDate,
                lockedFields = update.lockedFields intersect MOVIE_FIELDS,
            )
        )
    }

    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun updateTvShow(tvShow: TvShow, update: MetadataUpdate) {
        logger.info("Updating tv show [{}] metadata", tvShow.title)
        tvShowService.saveTvShow(
            tvShow.copy(
                title = update.title,
                sortTitle = sortTitle(update),
                originalTitle = update.originalTitle?.ifBlank { null },
                overview = update.overview?.ifBlank { null },
                parentalRating = update.parentalRating,
                releaseDate = update.releaseDate,
                status = update.status,
                lockedFields = update.lockedFields,
                episodeOrder = update.episodeOrder ?: tvShow.episodeOrder,
            )
        )
    }

    fun updateSeason(season: Season, update: MetadataUpdate) {
        logger.info("Updating season [{}] metadata", season.id)
        tvShowService.saveSeason(
            season.copy(
                title = update.title,
                overview = update.overview?.ifBlank { null },
                releaseDate = update.releaseDate,
                lockedFields = update.lockedFields intersect CHILD_FIELDS,
            )
        )
    }

    fun updateEpisode(episode: Episode, update: MetadataUpdate) {
        logger.info("Updating episode [{}] metadata", episode.id)
        tvShowService.saveEpisode(
            episode.copy(
                title = update.title,
                overview = update.overview?.ifBlank { null },
                releaseDate = update.releaseDate,
                lockedFields = update.lockedFields intersect CHILD_FIELDS,
            )
        )
    }

    private fun sortTitle(update: MetadataUpdate): String =
        update.sortTitle?.trim()?.takeIf { it.isNotBlank() && MetadataField.SORT_TITLE in update.lockedFields }
            ?: nameParser.cleanSortName(update.title)

    companion object {

        private val MOVIE_FIELDS = MetadataField.entries.toSet() - MetadataField.STATUS

        private val CHILD_FIELDS = setOf(MetadataField.TITLE, MetadataField.OVERVIEW, MetadataField.RELEASE_DATE)
    }
}
