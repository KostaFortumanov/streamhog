package me.fortumanov.streamhog.library.service

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.IdentifyQuery
import me.fortumanov.streamhog.library.domain.api.IdentifyCandidateResponse
import me.fortumanov.streamhog.library.domain.external.ExternalSearchResult
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.library.service.MetadataFixtures.externalTvShow
import me.fortumanov.streamhog.library.service.MetadataFixtures.tvShow
import org.mockito.Mockito.*

class MetadataIdentifyServiceTest : FunSpec({

    fun service(
        providers: List<VideoMetadataProvider>,
        tvShowService: TvShowService = mock(),
        libraryRefreshService: LibraryRefreshService = mock(),
    ): MetadataIdentifyService {
        val metadataProviders = mock<MetadataProviders>()
        `when`(metadataProviders.ordered()).thenReturn(providers)
        return MetadataIdentifyService(metadataProviders, mock(), tvShowService, libraryRefreshService)
    }

    fun searchResult(source: String, vararg ids: Pair<ExternalIdType, String>, overview: String? = null) =
        ExternalSearchResult(
            title = "The Office",
            originalTitle = null,
            year = 2005,
            overview = overview,
            posterUrl = null,
            externalIds = ids.toMap(),
            source = source,
        )

    test("should merge candidates of different providers sharing an id") {
        val tmdb = mock<VideoMetadataProvider>()
        val omdb = mock<VideoMetadataProvider>()
        val query = IdentifyQuery(title = "The Office", year = "2005", externalIds = emptyMap())
        `when`(tmdb.searchTvShows(query)).thenReturn(
            listOf(
                searchResult("TMDB", ExternalIdType.TMDB to "2316", ExternalIdType.IMDB to "tt0386676"),
                searchResult("TMDB", ExternalIdType.TMDB to "2996"),
            )
        )
        `when`(omdb.searchTvShows(query)).thenReturn(
            listOf(searchResult("OMDB", ExternalIdType.IMDB to "tt0386676", overview = "Paper company"))
        )

        val candidates = service(listOf(tmdb, omdb)).findTvShowCandidates(query.copy(title = " The Office "))

        candidates shouldBe listOf(
            IdentifyCandidateResponse(
                title = "The Office",
                originalTitle = null,
                year = 2005,
                overview = "Paper company",
                posterUrl = null,
                tmdbId = "2316",
                imdbId = "tt0386676",
                sources = listOf("TMDB", "OMDB"),
            ),
            IdentifyCandidateResponse(
                title = "The Office",
                originalTitle = null,
                year = 2005,
                overview = null,
                posterUrl = null,
                tmdbId = "2996",
                imdbId = null,
                sources = listOf("TMDB"),
            ),
        )
    }

    test("should accept pasted tmdb and imdb urls as ids") {
        val provider = mock<VideoMetadataProvider>()
        val service = service(listOf(provider))

        service.findMovieCandidates(
            IdentifyQuery(
                title = null,
                year = null,
                externalIds = mapOf(
                    ExternalIdType.TMDB to "https://www.themoviedb.org/movie/603-the-matrix",
                    ExternalIdType.IMDB to "https://www.imdb.com/title/tt0133093/?ref_=fn_al_tt_1",
                ),
            )
        )

        verify(provider).searchMovies(
            IdentifyQuery(
                title = null,
                year = null,
                externalIds = mapOf(ExternalIdType.TMDB to "603", ExternalIdType.IMDB to "tt0133093"),
            )
        )
    }

    test("should reject a search without title and ids") {
        shouldThrow<IllegalArgumentException> {
            service(emptyList()).findMovieCandidates(IdentifyQuery(title = " ", year = null, externalIds = emptyMap()))
        }
    }

    test("should reject an invalid imdb id") {
        shouldThrow<IllegalArgumentException> {
            service(emptyList()).findMovieCandidates(
                IdentifyQuery(title = null, year = null, externalIds = mapOf(ExternalIdType.IMDB to "1234"))
            )
        }
    }

    test("should store resolved ids, reset episode order and replace tv show metadata") {
        val tvShowService = mock<TvShowService>()
        val libraryRefreshService = mock<LibraryRefreshService>()
        val tmdb = mock<VideoMetadataProvider>()
        val chosen = mapOf(ExternalIdType.IMDB to "tt0386676")
        `when`(tmdb.identifyTvShow("", null, chosen)).thenReturn(
            externalTvShow().copy(
                externalIds = mapOf(ExternalIdType.TMDB to "2316", ExternalIdType.IMDB to "tt0386676")
            )
        )
        val tvShow = tvShow().copy(episodeOrder = EpisodeOrder.DVD, episodeOrders = listOf(EpisodeOrder.DVD))
        val expected = tvShow.copy(
            externalIds = mapOf(ExternalIdType.TMDB to "2316", ExternalIdType.IMDB to "tt0386676"),
            episodeOrder = EpisodeOrder.AIRED,
            episodeOrders = emptyList(),
        )
        `when`(tvShowService.saveTvShow(expected)).thenReturn(expected)

        service(listOf(tmdb), tvShowService, libraryRefreshService).identifyTvShow(tvShow, chosen)

        verify(tvShowService).saveTvShow(expected)
        verify(libraryRefreshService).replaceTvShowMetadata(expected)
    }

    test("should not change anything when no provider recognizes the ids") {
        val tvShowService = mock<TvShowService>()
        val provider = mock<VideoMetadataProvider>()

        shouldThrow<IllegalArgumentException> {
            service(listOf(provider), tvShowService)
                .identifyTvShow(tvShow(), mapOf(ExternalIdType.TMDB to "999999999"))
        }
        verifyNoInteractions(tvShowService)
    }
})
