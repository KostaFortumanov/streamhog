package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.MetadataField
import me.fortumanov.streamhog.library.domain.RefreshOptions
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.library.service.MetadataFixtures.episode
import me.fortumanov.streamhog.library.service.MetadataFixtures.externalEpisode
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

    context("refreshEpisode") {

        fun provider() = mock<VideoMetadataProvider>().also {
            `when`(it.findTvEpisodeDetails(externalIds, 1, 6, EpisodeOrder.AIRED))
                .thenReturn(externalEpisode("Crazy Handful of Nothin'", "Part one"))
            `when`(it.findTvEpisodeDetails(externalIds, 1, 7, EpisodeOrder.AIRED))
                .thenReturn(externalEpisode("A No-Rough-Stuff-Type Deal", "Part two"))
        }

        fun service(tvShowService: TvShowService, provider: VideoMetadataProvider = provider()): MetadataRefreshService {
            val metadataProviders = MetadataProviders(listOf(provider), mock())
            return MetadataRefreshService(
                tvShowService,
                mock(),
                mock(),
                mock(),
                metadataProviders,
                    NameParser(),
                mock(),
            )
        }

        val multiEpisodePath = "/tv/Breaking Bad/Season 1/Breaking Bad S01E06-E07.mkv"

        test("replacing metadata picks up the episode range from the file name") {
            val tvShowService = mock<TvShowService>()
            val episode = episode(multiEpisodePath, number = 6)
            val expected = episode.copy(
                endNumber = 7,
                title = "Crazy Handful of Nothin' / A No-Rough-Stuff-Type Deal",
                overview = "Episode 6 - Crazy Handful of Nothin'\nPart one\n\nEpisode 7 - A No-Rough-Stuff-Type Deal\nPart two",
            )
            `when`(tvShowService.saveEpisode(expected)).thenReturn(expected)

            service(tvShowService).refreshEpisode(episode, RefreshOptions(replaceMetadata = true, replaceImages = false))

            verify(tvShowService).saveEpisode(expected)
        }

        test("replacing metadata clears the range when the file now holds a single episode") {
            val tvShowService = mock<TvShowService>()
            val episode = episode("/tv/Breaking Bad/Season 1/Breaking Bad S01E06.mkv", number = 6, endNumber = 7)
            val expected = episode.copy(endNumber = null, title = "Crazy Handful of Nothin'", overview = "Part one")
            `when`(tvShowService.saveEpisode(expected)).thenReturn(expected)

            service(tvShowService).refreshEpisode(episode, RefreshOptions(replaceMetadata = true, replaceImages = false))

            verify(tvShowService).saveEpisode(expected)
        }

        test("keeps the stored range when the file name does not match the episode number") {
            val tvShowService = mock<TvShowService>()
            val episode = episode("/tv/Breaking Bad/Season 1/finale.mkv", number = 6, endNumber = 7)
            val expected = episode.copy(
                title = "Crazy Handful of Nothin' / A No-Rough-Stuff-Type Deal",
                overview = "Episode 6 - Crazy Handful of Nothin'\nPart one\n\nEpisode 7 - A No-Rough-Stuff-Type Deal\nPart two",
            )
            `when`(tvShowService.saveEpisode(expected)).thenReturn(expected)

            service(tvShowService).refreshEpisode(episode, RefreshOptions(replaceMetadata = true, replaceImages = false))

            verify(tvShowService).saveEpisode(expected)
        }

        test("refreshing images only does not change the stored range") {
            val tvShowService = mock<TvShowService>()
            val provider = provider()
            val episode = episode(multiEpisodePath, number = 6)

            service(tvShowService, provider)
                .refreshEpisode(episode, RefreshOptions(replaceMetadata = false, replaceImages = true))

            verify(provider, never()).findTvEpisodeDetails(externalIds, 1, 7, EpisodeOrder.AIRED)
            verifyNoInteractions(tvShowService)
        }
    }
})
