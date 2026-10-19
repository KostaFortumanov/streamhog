package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.TvShow
import me.fortumanov.streamhog.library.domain.TvShowStatus
import me.fortumanov.streamhog.library.domain.external.ExternalTvShow
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.mockito.Mockito.*
import java.time.LocalDate

class TvShowScanServiceTest : FunSpec({

    val externalIds = mapOf(ExternalIdType.TMDB to "1396")

    fun tvShow(status: TvShowStatus?) = TvShow(
        id = 1L,
        title = "Breaking Bad",
        sortTitle = "Breaking Bad",
        originalTitle = null,
        overview = null,
        parentalRating = null,
        releaseDate = LocalDate.of(2008, 1, 20),
        runtime = null,
        language = null,
        status = status,
        path = "/tv/Breaking Bad",
        externalIds = externalIds,
    )

    fun externalTvShow(status: TvShowStatus?) = ExternalTvShow(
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
    )

    fun service(tvShowService: TvShowService, provider: VideoMetadataProvider): TvShowScanService {
        val metadataProviders = mock<MetadataProviders>()
        `when`(metadataProviders.ordered()).thenReturn(listOf(provider))
        return TvShowScanService(tvShowService, mock(), metadataProviders, mock(), mock(), mock())
    }

    test("should update status when provider status changed") {
        val tvShowService = mock<TvShowService>()
        val provider = mock<VideoMetadataProvider>()
        val tvShow = tvShow(TvShowStatus.CONTINUING)
        `when`(provider.identifyTvShow("Breaking Bad", "2008", externalIds))
            .thenReturn(externalTvShow(TvShowStatus.ENDED))

        service(tvShowService, provider).refreshTvShowStatus(tvShow)

        verify(tvShowService).updateTvShowStatus(tvShow, TvShowStatus.ENDED)
    }

    test("should not update status when unchanged") {
        val tvShowService = mock<TvShowService>()
        val provider = mock<VideoMetadataProvider>()
        `when`(provider.identifyTvShow("Breaking Bad", "2008", externalIds))
            .thenReturn(externalTvShow(TvShowStatus.ENDED))

        service(tvShowService, provider).refreshTvShowStatus(tvShow(TvShowStatus.ENDED))

        verifyNoInteractions(tvShowService)
    }

    test("should swallow provider failures") {
        val tvShowService = mock<TvShowService>()
        val provider = mock<VideoMetadataProvider>()
        `when`(provider.identifyTvShow("Breaking Bad", "2008", externalIds))
            .thenThrow(IllegalStateException("tmdb down"))

        service(tvShowService, provider).refreshTvShowStatus(tvShow(null))

        verifyNoInteractions(tvShowService)
    }
})
