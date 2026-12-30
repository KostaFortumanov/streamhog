package me.fortumanov.streamhog.tmdb.repository

import me.fortumanov.streamhog.commons.config.RequestInterceptor
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.commons.util.queryParamIfPresent
import me.fortumanov.streamhog.configuration.service.MetadataConfiguration
import me.fortumanov.streamhog.tmdb.domain.*
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Repository
import org.springframework.web.client.RestClient
import org.springframework.web.client.body

@Repository
class TmdbApi(private val metadataConfiguration: MetadataConfiguration) {

    private val logger = loggerFor<TmdbApi>()

    private val api = RestClient.builder()
        .requestInterceptor(RequestInterceptor())
        .baseUrl(TmdbUrls.BASE_URL)
        .requestInterceptor { request, body, execution ->
            if (!request.headers.containsHeader(HttpHeaders.AUTHORIZATION)) {
                request.headers.setBearerAuth(metadataConfiguration.tmdbReadAccessToken)
            }
            execution.execute(request, body)
        }
        .build()

    val isConfigured: Boolean
        get() = metadataConfiguration.tmdbReadAccessToken.isNotBlank()

    fun validateToken(token: String): Boolean = runCatching {
        api.get()
            .uri("/authentication")
            .headers { it.setBearerAuth(token) }
            .retrieve()
            .toBodilessEntity()
        true
    }.getOrElse {
        logger.warn("Validating tmdb token failed with error [{}]", it.message)
        false
    }

    fun searchMovie(query: String, year: String? = null): TmdbResultsListResponse<TmdbMovie>? = runCatching {
        api.get()
            .uri {
                it.path("/search/movie")
                    .queryParam("query", "{query}")
                    .queryParamIfPresent("primary_release_year", year)
                    .build(query)
            }
            .retrieve()
            .body<TmdbResultsListResponse<TmdbMovie>>()
    }.getOrElse {
        logger.error("Searching tmdb movies failed with error [{}]", it.message, it)
        null
    }

    fun findByImdbId(imdbId: String): TmdbFindResponse? = runCatching {
        api.get()
            .uri("/find/{imdbId}?external_source=imdb_id", imdbId)
            .retrieve()
            .body<TmdbFindResponse>()
    }.getOrElse {
        logger.error("Find by imdb id [{}] failed with error [{}]", imdbId, it.message, it)
        null
    }

    fun findMovieByTmdbId(tmdbId: String): TmdbMovieDetails? = runCatching {
        api.get()
            .uri("/movie/$tmdbId?append_to_response=keywords,credits,images,release_dates&include_image_language=en-US,null")
            .retrieve()
            .body<TmdbMovieDetails>()
    }.getOrElse {
        logger.error("Find movie by tmdb id [{}] failed with error [{}]", tmdbId, it.message, it)
        null
    }

    fun searchTvShow(query: String, year: String? = null): TmdbResultsListResponse<TmdbTvShow>? = runCatching {
        api.get()
            .uri {
                it.path("/search/tv")
                    .queryParam("query", "{query}")
                    .queryParamIfPresent("first_air_date_year", year)
                    .build(query)
            }
            .retrieve()
            .body<TmdbResultsListResponse<TmdbTvShow>>()
    }.getOrElse {
        logger.error("Searching tmdb tv shows failed with error [{}]", it.message, it)
        null
    }

    fun findTvShowByTmdbId(tmdbId: String): TmdbTvShowDetails? = runCatching {
        api.get()
            .uri("/tv/$tmdbId?append_to_response=keywords,credits,images,content_ratings,external_ids,episode_groups&include_image_language=en-US,null")
            .retrieve()
            .body<TmdbTvShowDetails>()
    }.getOrElse {
        logger.error("Find tv show by tmdb id [{}] failed with error [{}]", tmdbId, it.message, it)
        null
    }

    fun findTvShowSeasonDetails(tmdbId: String, seasonNumber: Int): TmdbTvSeasonDetails? = runCatching {
        api.get()
            .uri("/tv/$tmdbId/season/$seasonNumber")
            .retrieve()
            .body<TmdbTvSeasonDetails>()
    }.getOrElse {
        logger.error("Find tv season details failed with error [{}]", it.message, it)
        null
    }

    fun findTvEpisodeDetails(tmdbId: String, seasonNumber: Int, episodeNumber: Int): TmdbTvEpisodeDetails? =
        runCatching {
            api.get()
                .uri("/tv/$tmdbId/season/$seasonNumber/episode/$episodeNumber?append_to_response=external_ids,credits,images&include_image_language=en-US,null")
                .retrieve()
                .body<TmdbTvEpisodeDetails>()
        }.getOrElse {
            logger.error("Find tv episode details failed with error [{}]", it.message, it)
            null
        }

    fun findPersonDetails(tmdbId: String): TmdbPersonDetails? = runCatching {
        api.get()
            .uri("/person/$tmdbId")
            .retrieve()
            .body<TmdbPersonDetails>()
    }.getOrElse {
        logger.error("Find person details failed with error [{}]", it.message, it)
        null
    }

    fun findMovieImages(tmdbId: String): TmdbImages? = findImages("/movie/$tmdbId/images")

    fun findTvShowImages(tmdbId: String): TmdbImages? = findImages("/tv/$tmdbId/images")

    fun findTvSeasonImages(tmdbId: String, seasonNumber: Int): TmdbImages? =
        findImages("/tv/$tmdbId/season/$seasonNumber/images")

    fun findTvEpisodeImages(tmdbId: String, seasonNumber: Int, episodeNumber: Int): TmdbImages? =
        findImages("/tv/$tmdbId/season/$seasonNumber/episode/$episodeNumber/images")

    private fun findImages(path: String): TmdbImages? = runCatching {
        api.get()
            .uri("$path?include_image_language=en,null")
            .retrieve()
            .body<TmdbImages>()
    }.getOrElse {
        logger.error("Find tmdb images [{}] failed with error [{}]", path, it.message, it)
        null
    }

    fun findTvShowEpisodeGroups(tmdbId: String): TmdbResultsListResponse<TmdbEpisodeGroupSummary>? = runCatching {
        api.get()
            .uri("/tv/$tmdbId/episode_groups")
            .retrieve()
            .body<TmdbResultsListResponse<TmdbEpisodeGroupSummary>>()
    }.getOrElse {
        logger.error("Find tv show [{}] episode groups failed with error [{}]", tmdbId, it.message, it)
        null
    }

    fun findEpisodeGroup(groupId: String): TmdbEpisodeGroupDetails? = runCatching {
        api.get()
            .uri("/tv/episode_group/$groupId")
            .retrieve()
            .body<TmdbEpisodeGroupDetails>()
    }.getOrElse {
        logger.error("Find episode group [{}] failed with error [{}]", groupId, it.message, it)
        null
    }
}
