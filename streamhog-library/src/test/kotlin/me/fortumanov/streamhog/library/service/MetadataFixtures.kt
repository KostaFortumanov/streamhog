package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.external.ExternalTvShow
import java.time.LocalDate

object MetadataFixtures {

    val externalIds = mapOf(ExternalIdType.TMDB to "1396")

    fun tvShow(
        status: TvShowStatus? = null,
        lockedFields: Set<MetadataField> = emptySet(),
    ) = TvShow(
        id = 1L,
        title = "Breaking Bad",
        sortTitle = "Breaking Bad",
        originalTitle = null,
        overview = "Original overview",
        parentalRating = null,
        releaseDate = LocalDate.of(2008, 1, 20),
        runtime = null,
        language = null,
        status = status,
        path = "/tv/Breaking Bad",
        externalIds = externalIds,
        lockedFields = lockedFields,
    )

    fun externalTvShow(
        status: TvShowStatus? = null,
        episodeOrders: List<EpisodeOrder> = emptyList(),
    ) = ExternalTvShow(
        title = "Breaking Bad",
        originalTitle = null,
        parentalRating = null,
        releaseDate = null,
        runtime = null,
        status = status,
        genres = emptyList(),
        people = emptyList(),
        overview = "",
        language = "en",
        ratings = emptyList(),
        images = emptyList(),
        keywords = emptyList(),
        externalIds = externalIds,
        episodeOrders = episodeOrders,
    )

    fun season(tvShow: TvShow = tvShow()) = Season(
        id = 2L,
        title = "Season 1",
        number = 1,
        overview = null,
        releaseDate = null,
        tvShow = tvShow,
    )
}
