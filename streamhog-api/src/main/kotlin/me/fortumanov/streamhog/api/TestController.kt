package me.fortumanov.streamhog.api

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.external.ExternalEpisode
import me.fortumanov.streamhog.library.domain.external.ExternalMovie
import me.fortumanov.streamhog.library.domain.external.ExternalSeason
import me.fortumanov.streamhog.library.domain.external.ExternalTvShow
import me.fortumanov.streamhog.library.repository.MovieRepository
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.library.service.FfProbeService
import me.fortumanov.streamhog.library.service.LibraryScannerService
import org.springframework.beans.factory.getBeansOfType
import org.springframework.context.ApplicationContext
import org.springframework.web.bind.annotation.*
import java.nio.file.Path

@RestController
@RequestMapping("/api")
class TestController(
    val applicationContext: ApplicationContext,
    val ffProbeService: FfProbeService,
    val movieRepository: MovieRepository,
    val libraryScannerService: LibraryScannerService,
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

    @GetMapping("/search/tv")
    fun searchTv(
        @RequestParam query: String,
        @RequestParam year: String?,
        @RequestParam providerId: String?,
        @RequestParam provider: String?,
    ): ExternalTvShow? = provider(provider).identifyTvShow(
        title = query,
        year = year,
        externalIds = providerId?.let { providerIds(it) } ?: emptyMap(),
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
        externalIds = providerId?.let { providerIds(it) } ?: emptyMap(),
    )

    @GetMapping("/season/{season}")
    fun seasonDetails(
        @PathVariable season: Int,
        @RequestParam providerId: String,
        @RequestParam provider: String?,
    ): ExternalSeason? = provider(provider).findTvSeasonDetails(providerIds(providerId), season)

    @GetMapping("/season/{season}/episode/{episode}")
    fun episodeDetails(
        @PathVariable season: Int,
        @PathVariable episode: Int,
        @RequestParam providerId: String,
        @RequestParam provider: String?,
    ): ExternalEpisode? = provider(provider).findTvEpisodeDetails(providerIds(providerId), season, episode)

    @GetMapping("/probe")
    fun probeTest(@RequestParam filePath: String) = ffProbeService.probeFile(Path.of(filePath))

    @GetMapping("/scan")
    fun scanTest() = libraryScannerService.scanAllLibraries()

    private fun provider(provider: String?) =
        videoMetadataProvidersMap[provider] ?: videoMetadataProvidersMap["TmdbMetadataProvider"]!!

    private fun providerIds(providerId: String) = mapOf(
        ExternalIdType.IMDB to providerId,
        ExternalIdType.TMDB to providerId,
    )
}
