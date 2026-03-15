package me.fortumanov.streamhog.api

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.Movie
import me.fortumanov.streamhog.library.domain.external.ExternalEpisode
import me.fortumanov.streamhog.library.domain.external.ExternalMovie
import me.fortumanov.streamhog.library.domain.external.ExternalSeason
import me.fortumanov.streamhog.library.domain.external.ExternalTvShow
import me.fortumanov.streamhog.library.repository.MovieRepository
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.library.service.FfProbeService
import org.springframework.beans.factory.getBeansOfType
import org.springframework.context.ApplicationContext
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

@RestController
@RequestMapping("/api")
class TestController(
    val applicationContext: ApplicationContext,
    val ffProbeService: FfProbeService,
    val movieRepository: MovieRepository,
) {

    val logger = loggerFor<TestController>()

    val videoMetadataProvidersMap: Map<String, VideoMetadataProvider> by lazy {
        applicationContext.getBeansOfType<VideoMetadataProvider>().values.associateBy { provider ->
            provider.javaClass.simpleName
        }.also { providers ->
            providers.forEach { (name, provider) ->
                logger.info("Loaded video metadata provider service bean [{}-{}]", name, provider.javaClass.name)
            }
        }
    }

    @GetMapping("/admin")
    fun adminTest() = "admin"

    @GetMapping("/test")
    fun test() = movieRepository.findAll()

    @GetMapping("/test/save")
    fun testSave() = movieRepository.save(
        Movie(
            id = 0L,
            title = "test",
            originalTitle = "test",
            overview = "test",
            parentalRating = null,
            releaseDate = LocalDate.now(),
            runtime = "123",
            language = "mk",
            country = "Macedonia",
            poster = null,
            backdrop = null,
            thumbnail = null,
            logo = null,
            externalIds = mapOf(
                ExternalIdType.IMDB to "tt123456",
                ExternalIdType.TMDB to "123123"
            ),
        )
    )

    @GetMapping("/search/tv")
    fun searchTv(
        @RequestParam query: String,
        @RequestParam year: String?,
        @RequestParam providerId: String?,
        @RequestParam provider: String?,
    ): ExternalTvShow? = provider(provider).identifyTvShow(
        title = query,
        year = year,
        providerId = providerId,
    )

    @GetMapping("/search/movie")
    fun searchMovie(
        @RequestParam query: String,
        @RequestParam year: String?,
        @RequestParam providerId: String?,
        @RequestParam provider: String?,
    ): ExternalMovie? = provider(provider).identifyMovie(
        title = query,
        year = year,
        providerId = providerId,
    )

    @GetMapping("/season/{season}")
    fun seasonDetails(
        @PathVariable season: Int,
        @RequestParam providerId: String,
        @RequestParam provider: String?,
    ): ExternalSeason? = provider(provider).findTvSeasonDetails(providerId, season)

    @GetMapping("/season/{season}/episode/{episode}")
    fun episodeDetails(
        @PathVariable season: Int,
        @PathVariable episode: Int,
        @RequestParam providerId: String,
        @RequestParam provider: String?,
    ): ExternalEpisode? = provider(provider).findTvEpisodeDetails(providerId, season, episode)

    @GetMapping("/probe")
    fun probeTest(@RequestParam filePath: String) = ffProbeService.probeFile(filePath)

    private fun provider(provider: String?) =
        videoMetadataProvidersMap[provider] ?: videoMetadataProvidersMap["TmdbMetadataProvider"]!!
}
