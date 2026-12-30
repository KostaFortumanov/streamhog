package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.external.ExternalEpisode
import me.fortumanov.streamhog.library.domain.external.ExternalPerson
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.time.LocalDate

class MetadataProvidersTest : FunSpec({

    val externalIds = mapOf(ExternalIdType.TMDB to "2316")
    val steve = ExternalPerson(name = "Steve Carell", role = "Actor", character = "Michael Scott")
    val rainn = ExternalPerson(name = "Rainn Wilson", role = "Actor", character = "Dwight Schrute")

    fun episode(title: String, overview: String?, people: List<ExternalPerson>, releaseDate: LocalDate? = null) =
        ExternalEpisode(
            title = title,
            overview = overview,
            releaseDate = releaseDate,
            externalIds = mapOf(ExternalIdType.TMDB to title),
            ratings = emptyList(),
            image = null,
            people = people,
        )

    fun service(vararg providers: VideoMetadataProvider): MetadataProviders {
        providers.forEach { `when`(it.isConfigured()).thenReturn(true) }
        return MetadataProviders(providers.toList(), mock())
    }

    test("leaves out providers that aren't configured") {
        val configured = mock<VideoMetadataProvider>()
        val unconfigured = mock<VideoMetadataProvider>()
        `when`(configured.isConfigured()).thenReturn(true)

        MetadataProviders(listOf(unconfigured, configured), mock()).ordered() shouldBe listOf(configured)
    }

    test("returns the single episode unchanged") {
        val provider = mock<VideoMetadataProvider>()
        val single = episode("Beach Games", "Michael holds a contest", listOf(steve))
        `when`(provider.findTvEpisodeDetails(externalIds, 3, 22, EpisodeOrder.AIRED)).thenReturn(single)

        service(provider).findTvEpisodeDetails(externalIds, 3, 22..22, EpisodeOrder.AIRED) shouldBe single
    }

    test("merges every episode of a multi episode file") {
        val provider = mock<VideoMetadataProvider>()
        val first = episode("The Job (1)", "Part one", listOf(steve), LocalDate.of(2007, 5, 17))
        val second = episode("The Job (2)", "Part two", listOf(steve, rainn), LocalDate.of(2007, 5, 17))
        `when`(provider.findTvEpisodeDetails(externalIds, 3, 24, EpisodeOrder.AIRED)).thenReturn(first)
        `when`(provider.findTvEpisodeDetails(externalIds, 3, 25, EpisodeOrder.AIRED)).thenReturn(second)

        service(provider).findTvEpisodeDetails(externalIds, 3, 24..25, EpisodeOrder.AIRED) shouldBe first.copy(
            title = "The Job (1) / The Job (2)",
            overview = "Episode 24 - The Job (1)\nPart one\n\nEpisode 25 - The Job (2)\nPart two",
            people = listOf(steve, rainn),
        )
    }

    test("falls back to the next provider per episode") {
        val primary = mock<VideoMetadataProvider>()
        val fallback = mock<VideoMetadataProvider>()
        val first = episode("The Job (1)", null, emptyList())
        val second = episode("The Job (2)", "Part two", emptyList())
        `when`(primary.findTvEpisodeDetails(externalIds, 3, 24, EpisodeOrder.AIRED)).thenReturn(first)
        `when`(fallback.findTvEpisodeDetails(externalIds, 3, 25, EpisodeOrder.AIRED)).thenReturn(second)

        service(primary, fallback).findTvEpisodeDetails(externalIds, 3, 24..25, EpisodeOrder.AIRED) shouldBe first.copy(
            title = "The Job (1) / The Job (2)",
            overview = "Episode 25 - The Job (2)\nPart two",
        )
    }

    test("returns null when no episode is found") {
        service(mock()).findTvEpisodeDetails(externalIds, 3, 24..25, EpisodeOrder.AIRED) shouldBe null
    }

    test("keeps one entry per person and role when providers differ per episode") {
        val tmdb = mock<VideoMetadataProvider>()
        val omdb = mock<VideoMetadataProvider>()
        val tmdbDirector =
            ExternalPerson(name = "Paul Feig", role = "Director", externalIds = mapOf(ExternalIdType.TMDB to "42"))
        val omdbDirector = ExternalPerson(name = "Paul Feig", role = "Director")
        `when`(tmdb.findTvEpisodeDetails(externalIds, 6, 17, EpisodeOrder.AIRED))
            .thenReturn(episode("Part 1", null, listOf(tmdbDirector)))
        `when`(omdb.findTvEpisodeDetails(externalIds, 6, 18, EpisodeOrder.AIRED))
            .thenReturn(episode("Part 2", null, listOf(omdbDirector, steve)))

        service(tmdb, omdb).findTvEpisodeDetails(externalIds, 6, 17..18, EpisodeOrder.AIRED)?.people shouldBe
                listOf(tmdbDirector, steve)
    }
})
