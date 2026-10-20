package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.MetadataField
import me.fortumanov.streamhog.library.domain.RefreshOptions
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.library.service.MetadataFixtures.externalIds
import me.fortumanov.streamhog.library.service.MetadataFixtures.externalTvShow
import me.fortumanov.streamhog.library.service.MetadataFixtures.tvShow
import org.mockito.Mockito.*

class MetadataRefreshServiceTest : FunSpec({

    test("should keep locked fields when replacing tv show metadata") {
        val tvShowService = mock<TvShowService>()
        val provider = mock<VideoMetadataProvider>()
        val metadataProviders = mock<MetadataProviders>()
        `when`(metadataProviders.ordered()).thenReturn(listOf(provider))
        val service = MetadataRefreshService(
            tvShowService,
            mock(),
            mock(),
            mock(),
            metadataProviders,
            NameParser(),
            mock(),
        )

        val tvShow = tvShow(lockedFields = setOf(MetadataField.TITLE, MetadataField.OVERVIEW)).copy(title = "My Title")
        val external = externalTvShow(episodeOrders = listOf(EpisodeOrder.DVD))
            .copy(title = "TMDB Title", overview = "TMDB overview", originalTitle = "Original")
        `when`(provider.identifyTvShow("My Title", "2008", externalIds)).thenReturn(external)
        val expected = tvShow.copy(
            sortTitle = "my title",
            originalTitle = "Original",
            releaseDate = null,
            language = "en",
            episodeOrders = listOf(EpisodeOrder.DVD),
        )
        `when`(tvShowService.saveTvShow(expected)).thenReturn(expected)

        service.refreshTvShow(tvShow, RefreshOptions(replaceMetadata = true, replaceImages = false))

        verify(tvShowService).saveTvShow(expected)
    }

    test("should store episode orders without replacing metadata") {
        val tvShowService = mock<TvShowService>()
        val provider = mock<VideoMetadataProvider>()
        val metadataProviders = mock<MetadataProviders>()
        `when`(metadataProviders.ordered()).thenReturn(listOf(provider))
        val service = MetadataRefreshService(
            tvShowService,
            mock(),
            mock(),
            mock(),
            metadataProviders,
            NameParser(),
            mock(),
        )

        val tvShow = tvShow()
        `when`(provider.identifyTvShow("Breaking Bad", "2008", externalIds))
            .thenReturn(externalTvShow(episodeOrders = listOf(EpisodeOrder.ABSOLUTE)))

        service.refreshTvShow(tvShow, RefreshOptions(replaceMetadata = false, replaceImages = true))

        verify(tvShowService).saveTvShow(tvShow.copy(episodeOrders = listOf(EpisodeOrder.ABSOLUTE)))
    }
})
