package me.fortumanov.streamhog.opensubtitles.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.external.SubtitleSearchQuery
import me.fortumanov.streamhog.opensubtitles.domain.OpenSubtitlesAttributes
import me.fortumanov.streamhog.opensubtitles.domain.OpenSubtitlesFile
import me.fortumanov.streamhog.opensubtitles.domain.OpenSubtitlesSubtitle
import me.fortumanov.streamhog.opensubtitles.service.OpenSubtitlesProvider.Companion.searchParams
import me.fortumanov.streamhog.opensubtitles.service.OpenSubtitlesProvider.Companion.toExternalSubtitle
import java.time.LocalDate

class OpenSubtitlesProviderTest : FunSpec({

    fun query(
        externalIds: Map<ExternalIdType, String> = emptyMap(),
        parentExternalIds: Map<ExternalIdType, String> = emptyMap(),
        season: Int? = null,
        episode: Int? = null,
        text: String? = null,
    ) = SubtitleSearchQuery(
        hash = "8e245d9679d31e12",
        externalIds = externalIds,
        parentExternalIds = parentExternalIds,
        seasonNumber = season,
        episodeNumber = episode,
        languages = listOf("ger", "eng", "fre"),
        query = text,
    )

    context("searchParams") {

        test("movie by imdb id and hash with two letter languages") {
            searchParams(query(mapOf(ExternalIdType.IMDB to "tt0111161", ExternalIdType.TMDB to "278"))) shouldBe mapOf(
                "moviehash" to "8e245d9679d31e12",
                "languages" to "de,en,fr",
                "imdb_id" to "111161",
            )
        }

        test("movie by tmdb id without imdb id") {
            searchParams(query(mapOf(ExternalIdType.TMDB to "278")))["tmdb_id"] shouldBe "278"
        }

        test("episode without own ids uses the show ids and numbering") {
            searchParams(query(parentExternalIds = mapOf(ExternalIdType.TMDB to "1399"), season = 2, episode = 5)) shouldBe
                    mapOf(
                        "moviehash" to "8e245d9679d31e12",
                        "languages" to "de,en,fr",
                        "parent_tmdb_id" to "1399",
                        "season_number" to "2",
                        "episode_number" to "5",
                    )
        }

        test("episode with own imdb id") {
            val params = searchParams(
                query(
                    externalIds = mapOf(ExternalIdType.IMDB to "tt1480055"),
                    parentExternalIds = mapOf(ExternalIdType.IMDB to "tt0944947"),
                    season = 1,
                    episode = 1,
                )
            )
            params["imdb_id"] shouldBe "1480055"
            params.containsKey("parent_imdb_id") shouldBe false
        }

        test("text query replaces ids") {
            val params = searchParams(query(mapOf(ExternalIdType.IMDB to "tt0111161"), text = "The Shawshank"))
            params["query"] shouldBe "the shawshank"
            params.containsKey("imdb_id") shouldBe false
        }
    }

    context("toExternalSubtitle") {

        fun subtitle(language: String?, files: List<OpenSubtitlesFile>) = OpenSubtitlesSubtitle(
            id = "1",
            attributes = OpenSubtitlesAttributes(
                language = language,
                downloadCount = 42,
                hearingImpaired = true,
                foreignPartsOnly = true,
                fromTrusted = null,
                moviehashMatch = true,
                uploadDate = "2021-01-12T05:47:46.000Z",
                ratings = 0.0,
                release = "Movie.2020.1080p.BluRay",
                files = files,
            ),
        )

        test("maps attributes and region language codes") {
            val mapped = toExternalSubtitle(subtitle("pt-br", listOf(OpenSubtitlesFile(123, "movie.srt"))))!!

            mapped.fileId shouldBe "123"
            mapped.language shouldBe "por"
            mapped.hashMatch shouldBe true
            mapped.forced shouldBe true
            mapped.hearingImpaired shouldBe true
            mapped.trusted shouldBe false
            mapped.rating shouldBe null
            mapped.uploadDate shouldBe LocalDate.of(2021, 1, 12)
        }

        test("skips subtitles without files") {
            toExternalSubtitle(subtitle("en", emptyList())) shouldBe null
        }
    }
})
