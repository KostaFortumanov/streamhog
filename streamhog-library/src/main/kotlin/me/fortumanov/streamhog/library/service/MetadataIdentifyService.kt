package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.api.IdentifyCandidateResponse
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import me.fortumanov.streamhog.library.domain.external.ExternalSearchResult
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.stereotype.Service

@Service
class MetadataIdentifyService(
    private val metadataProviders: MetadataProviders,
    private val movieService: MovieService,
    private val tvShowService: TvShowService,
    private val libraryRefreshService: LibraryRefreshService,
) {

    private val logger = loggerFor<MetadataIdentifyService>()

    fun findMovieCandidates(query: IdentifyQuery): List<IdentifyCandidateResponse> =
        findCandidates(normalize(query)) { provider, normalized -> provider.searchMovies(normalized) }

    fun findTvShowCandidates(query: IdentifyQuery): List<IdentifyCandidateResponse> =
        findCandidates(normalize(query)) { provider, normalized -> provider.searchTvShows(normalized) }

    fun identifyMovie(movie: Movie, externalIds: ExternalIds) {
        val resolved = resolveExternalIds(normalizeIds(externalIds)) { provider, ids ->
            provider.identifyMovie(title = "", year = null, externalIds = ids)?.externalIds
        }
        val updated = movieService.saveMovie(movie.copy(externalIds = resolved))
        libraryRefreshService.replaceMovieMetadata(updated)
    }

    fun identifyTvShow(tvShow: TvShow, externalIds: ExternalIds) {
        val resolved = resolveExternalIds(normalizeIds(externalIds)) { provider, ids ->
            provider.identifyTvShow(title = "", year = null, externalIds = ids)?.externalIds
        }
        val updated = tvShowService.saveTvShow(
            tvShow.copy(externalIds = resolved, episodeOrder = EpisodeOrder.AIRED, episodeOrders = emptyList())
        )
        tvShowService.findSeasonsByTvShowId(tvShow.id).forEach { season ->
            tvShowService.findEpisodesBySeasonId(season.id)
                .filter { it.externalIds.isNotEmpty() }
                .forEach { tvShowService.saveEpisode(it.copy(externalIds = emptyMap())) }
        }
        libraryRefreshService.replaceTvShowMetadata(updated)
    }

    private fun findCandidates(
        query: IdentifyQuery,
        search: (VideoMetadataProvider, IdentifyQuery) -> List<ExternalSearchResult>,
    ): List<IdentifyCandidateResponse> {
        require(!query.title.isNullOrBlank() || query.externalIds.isNotEmpty()) {
            "Enter a title, a TMDB id or an IMDb id"
        }

        val results = metadataProviders.ordered().flatMap { provider ->
            runCatching { search(provider, query) }.getOrElse {
                logger.error("Searching [{}] for identify candidates failed with error [{}]", provider.name, it.message, it)
                emptyList()
            }
        }

        return results.fold(emptyList()) { candidates, result ->
            val match = candidates.find { sharesId(it, result.externalIds) }
            if (match == null) {
                candidates + toCandidate(result)
            } else {
                candidates.map { if (it === match) merge(it, result) else it }
            }
        }
    }

    private fun resolveExternalIds(
        externalIds: ExternalIds,
        identify: (VideoMetadataProvider, ExternalIds) -> ExternalIds?,
    ): ExternalIds {
        require(externalIds.isNotEmpty()) { "A TMDB id or an IMDb id is required" }

        val identified = metadataProviders.ordered().mapNotNull { provider ->
            runCatching { identify(provider, externalIds) }.getOrElse {
                logger.error("Identifying with [{}] failed with error [{}]", provider.name, it.message, it)
                null
            }
        }
        require(identified.isNotEmpty()) { "No metadata provider recognizes ids $externalIds" }

        return identified.fold(externalIds) { resolved, ids -> ids + resolved }
    }

    private fun sharesId(candidate: IdentifyCandidateResponse, externalIds: ExternalIds): Boolean =
        (candidate.tmdbId != null && candidate.tmdbId == externalIds[ExternalIdType.TMDB]) ||
            (candidate.imdbId != null && candidate.imdbId == externalIds[ExternalIdType.IMDB])

    private fun toCandidate(result: ExternalSearchResult) = IdentifyCandidateResponse(
        title = result.title,
        originalTitle = result.originalTitle,
        year = result.year,
        overview = result.overview,
        posterUrl = result.posterUrl,
        tmdbId = result.externalIds[ExternalIdType.TMDB],
        imdbId = result.externalIds[ExternalIdType.IMDB],
        sources = listOf(result.source),
    )

    private fun merge(candidate: IdentifyCandidateResponse, result: ExternalSearchResult) = candidate.copy(
        originalTitle = candidate.originalTitle ?: result.originalTitle,
        year = candidate.year ?: result.year,
        overview = candidate.overview ?: result.overview,
        posterUrl = candidate.posterUrl ?: result.posterUrl,
        tmdbId = candidate.tmdbId ?: result.externalIds[ExternalIdType.TMDB],
        imdbId = candidate.imdbId ?: result.externalIds[ExternalIdType.IMDB],
        sources = (candidate.sources + result.source).distinct(),
    )

    private fun normalize(query: IdentifyQuery) = query.copy(
        title = query.title?.trim()?.takeIf { it.isNotEmpty() },
        year = query.year?.trim()?.takeIf { it.isNotEmpty() },
        externalIds = normalizeIds(query.externalIds),
    )

    private fun normalizeIds(externalIds: ExternalIds): ExternalIds = externalIds.mapNotNull { [type, value] ->
        val id = when (type) {
            ExternalIdType.TMDB -> TMDB_ID.find(value.trim())?.groupValues?.get(1)
            ExternalIdType.IMDB -> IMDB_ID.find(value.trim())?.value
        }
        require(value.isBlank() || id != null) { "[$value] isn't a valid ${type.name} id" }
        id?.let { type to it }
    }.toMap()

    companion object {

        private val TMDB_ID = Regex("""(?:^|/(?:movie|tv)/)(\d+)""")
        private val IMDB_ID = Regex("""tt\d+""")
    }
}
