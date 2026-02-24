package me.fortumanov.streamhog.tmdb.repository

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.tmdb.domain.TmdbSearchTvShowResponse
import me.fortumanov.streamhog.tmdb.domain.TmdbTvShowDetails
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import org.springframework.web.client.body

@Service
class TmdbApi(
    // TODO use later implemented config
    @Value($$"${tmdb.read-access-token}") val token: String,
) {

    private val logger = loggerFor<TmdbApi>()

    private val api = RestClient.builder()
        .baseUrl("https://api.themoviedb.org/3")
        .defaultHeaders { it.setBearerAuth(token) }
        .build()

    fun searchTvShow(query: String, year: String?): TmdbSearchTvShowResponse? = runCatching {
        api.get()
            .uri("/search/tv?query=$query&first_air_date_year=$year")
            .retrieve()
            .body<TmdbSearchTvShowResponse>()
    }.getOrElse {
        logger.error("Searching tmdb tv shows failed with error [{}]", it.message, it)
        null
    }

    fun findTvShowByProviderId(providerId: String): TmdbTvShowDetails? = runCatching {
        api.get()
            .uri("/tv/$providerId")
            .retrieve()
            .body<TmdbTvShowDetails>()
    }.getOrElse {
        logger.error("Find tv show by tmdb id failed with error [{}]", it.message, it)
        null
    }
}
