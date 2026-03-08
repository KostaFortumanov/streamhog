package me.fortumanov.streamhog.api

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ExternalTvShow
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.library.service.FfProbeService
import org.springframework.beans.factory.getBeansOfType
import org.springframework.context.ApplicationContext
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class TestController(
    val applicationContext: ApplicationContext,
    val ffProbeService: FfProbeService,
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
    fun test() = "test"

    @GetMapping("/search/tv")
    fun searchTv(
        @RequestParam query: String,
        @RequestParam year: String?,
        @RequestParam providerId: String?,
    ): ExternalTvShow? = videoMetadataProvidersMap["TmdbMetadataProvider"]?.identifyTvShow(
        title = query,
        year = year,
        providerId = providerId,
    ) ?: run {
        logger.warn("No video metadata provider named [TmdbMetadataProvider] was found")
        null
    }

    @GetMapping("/probe")
    fun probeTest(@RequestParam filePath: String) = ffProbeService.probeFile(filePath)
}
