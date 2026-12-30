package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.IdentifyQuery
import me.fortumanov.streamhog.library.domain.ImageTarget
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.external.*

interface VideoMetadataProvider {

    val name: String

    fun isConfigured(): Boolean

    fun identifyMovie(title: String, year: String?, externalIds: ExternalIds): ExternalMovie?

    fun identifyTvShow(title: String, year: String?, externalIds: ExternalIds): ExternalTvShow?

    fun searchMovies(query: IdentifyQuery): List<ExternalSearchResult> = emptyList()

    fun searchTvShows(query: IdentifyQuery): List<ExternalSearchResult> = emptyList()

    fun findTvSeasonDetails(externalIds: ExternalIds, seasonNumber: Int, episodeOrder: EpisodeOrder): ExternalSeason?

    fun findTvEpisodeDetails(
        externalIds: ExternalIds,
        seasonNumber: Int,
        episodeNumber: Int,
        episodeOrder: EpisodeOrder,
    ): ExternalEpisode?

    fun findPersonDetails(externalIds: ExternalIds): ExternalPersonDetails?

    fun findImages(
        target: ImageTarget,
        type: ImageType,
        externalIds: ExternalIds,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
        episodeOrder: EpisodeOrder = EpisodeOrder.AIRED,
    ): List<ExternalImageCandidate> = emptyList()

    fun imageHosts(): Set<String> = emptySet()
}
