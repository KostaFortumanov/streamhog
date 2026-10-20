package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import me.fortumanov.streamhog.library.domain.MetadataField
import me.fortumanov.streamhog.library.domain.TvShowStatus
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.library.service.MetadataFixtures.externalIds
import me.fortumanov.streamhog.library.service.MetadataFixtures.externalTvShow
import me.fortumanov.streamhog.library.service.MetadataFixtures.tvShow
import org.mockito.Mockito.*

class TvShowScanServiceTest : FunSpec({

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

    test("should not refresh locked status") {
        val tvShowService = mock<TvShowService>()
        val provider = mock<VideoMetadataProvider>()

        service(tvShowService, provider).refreshTvShowStatus(
            tvShow(TvShowStatus.CONTINUING, lockedFields = setOf(MetadataField.STATUS))
        )

        verifyNoInteractions(provider)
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
