package me.fortumanov.streamhog.omdb.repository

import me.fortumanov.streamhog.commons.config.RequestInterceptor
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.commons.util.queryParamIfPresent
import me.fortumanov.streamhog.configuration.service.MetadataConfiguration
import me.fortumanov.streamhog.omdb.domain.*
import org.springframework.stereotype.Repository
import org.springframework.web.client.RestClient
import org.springframework.web.client.body

@Repository
class OmdbApi(private val metadataConfiguration: MetadataConfiguration) {

    private val logger = loggerFor<OmdbApi>()

    private val api = RestClient.builder()
        .requestInterceptor(RequestInterceptor())
        .baseUrl("https://www.omdbapi.com/")
        .build()

    private val apiKey: String
        get() = metadataConfiguration.omdbApiKey

    val isConfigured: Boolean
        get() = apiKey.isNotBlank()

    fun validateKey(key: String): Boolean = runCatching {
        api.get()
            .uri {
                it.queryParam("apiKey", key)
                    .queryParam("i", VALIDATION_IMDB_ID)
                    .build()
            }.retrieve()
            .body<Map<String, Any?>>()
            ?.get("Response") == "True"
    }.getOrElse {
        logger.warn("Validating omdb key failed with error [{}]", it.message)
        false
    }

    fun search(title: String, year: String?, type: OmdbType): OmdbSearchResponse? = runCatching {
        api.get()
            .uri {
                it.queryParam("apiKey", apiKey)
                    .queryParam("type", type.value)
                    .queryParam("s", title)
                    .queryParamIfPresent("y", year)
                    .build()
            }.retrieve()
            .body<OmdbSearchResponse>()
    }.getOrElse {
        logger.error("Searching omdb [{}] failed with error [{}]", type, it.message, it)
        null
    }

    fun findByImdbId(imdbId: String): OmdbItemResponse? = runCatching {
        api.get()
            .uri {
                it.queryParam("apiKey", apiKey)
                    .queryParam("i", imdbId)
                    .queryParam("plot", OmdbPlot.FULL.value)
                    .build()
            }.retrieve()
            .body<OmdbItemResponse>()
    }.getOrElse {
        logger.error("Omdb find by imdb id failed with error [{}]", it.message, it)
        null
    }

    fun findTvSeasonDetails(imdbId: String, season: Int): OmdbSeasonResponse? = runCatching {
        api.get()
            .uri {
                it.queryParam("apiKey", apiKey)
                    .queryParam("i", imdbId)
                    .queryParam("season", season)
                    .build()
            }.retrieve()
            .body<OmdbSeasonResponse>()
    }.getOrElse {
        logger.error("Omdb find season failed with error [{}]", it.message, it)
        null
    }

    fun findTvEpisodeDetails(imdbId: String, season: Int, episode: Int): OmdbItemResponse? = runCatching {
        api.get()
            .uri {
                it.queryParam("apiKey", apiKey)
                    .queryParam("i", imdbId)
                    .queryParam("season", season)
                    .queryParam("episode", episode)
                    .build()
            }.retrieve()
            .body<OmdbItemResponse>()
    }.getOrElse {
        logger.error("Omdb find episode failed with error [{}]", it.message, it)
        null
    }

    companion object {

        private const val VALIDATION_IMDB_ID = "tt0111161"
    }
}
