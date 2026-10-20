package me.fortumanov.streamhog.tmdb.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.tmdb.domain.*
import me.fortumanov.streamhog.tmdb.repository.TmdbApi
import org.mockito.Mockito.*

class TmdbEpisodeGroupResolverTest : FunSpec({

    fun episode(order: Int, season: Int, episode: Int) = TmdbEpisodeGroupEpisode(order, season, episode, null)

    val dvdGroup = TmdbEpisodeGroupDetails(
        id = "dvd",
        name = "DVD Order",
        type = 3,
        groups = listOf(
            TmdbEpisodeGroup(
                id = "s1",
                name = "Season 1",
                order = 1,
                episodes = listOf(episode(2, 1, 1), episode(0, 1, 11), episode(1, 1, 2)),
            ),
        ),
    )

    fun tmdbApi(): TmdbApi = mock<TmdbApi>().also {
        `when`(it.findTvShowEpisodeGroups("1437")).thenReturn(
            TmdbResultsListResponse(
                listOf(
                    TmdbEpisodeGroupSummary("aired", "Original", 1, 1, 14),
                    TmdbEpisodeGroupSummary("dvd", "DVD Order", 3, 1, 14),
                    TmdbEpisodeGroupSummary("dvd2", "Blu-ray", 3, 1, 14),
                )
            )
        )
        `when`(it.findEpisodeGroup("dvd")).thenReturn(dvdGroup)
    }

    test("should map dvd order episode to aired episode") {
        val resolver = TmdbEpisodeGroupResolver(tmdbApi())

        resolver.resolveEpisode("1437", EpisodeOrder.DVD, 1, 1) shouldBe episode(0, 1, 11)
        resolver.resolveEpisode("1437", EpisodeOrder.DVD, 1, 3) shouldBe episode(2, 1, 1)
    }

    test("should return null for missing order or position") {
        val resolver = TmdbEpisodeGroupResolver(tmdbApi())

        resolver.resolveEpisode("1437", EpisodeOrder.ABSOLUTE, 1, 1) shouldBe null
        resolver.resolveEpisode("1437", EpisodeOrder.DVD, 1, 4) shouldBe null
        resolver.resolveSeason("1437", EpisodeOrder.DVD, 2) shouldBe null
    }

    test("should cache episode groups") {
        val tmdbApi = tmdbApi()
        val resolver = TmdbEpisodeGroupResolver(tmdbApi)

        resolver.resolveEpisode("1437", EpisodeOrder.DVD, 1, 1)
        resolver.resolveEpisode("1437", EpisodeOrder.DVD, 1, 2)

        verify(tmdbApi, times(1)).findTvShowEpisodeGroups("1437")
        verify(tmdbApi, times(1)).findEpisodeGroup("dvd")
    }

    test("should list available orders without aired") {
        val resolver = TmdbEpisodeGroupResolver(tmdbApi())

        resolver.episodeOrders(
            listOf(
                TmdbEpisodeGroupSummary("a", "a", 6, 1, 1),
                TmdbEpisodeGroupSummary("b", "b", 1, 1, 1),
                TmdbEpisodeGroupSummary("c", "c", 3, 1, 1),
                TmdbEpisodeGroupSummary("d", "d", 3, 1, 1),
            )
        ) shouldBe listOf(EpisodeOrder.DVD, EpisodeOrder.PRODUCTION)
    }
})
