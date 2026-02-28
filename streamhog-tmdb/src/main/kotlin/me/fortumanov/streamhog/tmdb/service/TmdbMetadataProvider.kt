package me.fortumanov.streamhog.tmdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ExternalEpisode
import me.fortumanov.streamhog.library.domain.ExternalMovie
import me.fortumanov.streamhog.library.domain.ExternalSeason
import me.fortumanov.streamhog.library.domain.ExternalTvShow
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.tmdb.repository.TmdbApi
import org.springframework.stereotype.Service

@Service
class TmdbMetadataProvider(private val tmdbApi: TmdbApi) : VideoMetadataProvider {

    private val logger = loggerFor<TmdbMetadataProvider>()

    override fun identifyMovie(title: String, year: String?, providerId: String?): ExternalMovie? {
        val movieDetails = providerId?.let {
            tmdbApi.findMovieByTmdbId(it)
        } ?: tmdbApi.searchMovie(title, year)?.results?.firstOrNull()?.id?.let {
            tmdbApi.findMovieByTmdbId(it.toString())
        }

        return if (movieDetails != null) {
            // TODO map
            ExternalMovie(name = movieDetails.id.toString())
        } else {
            logger.warn(
                "Failed identifying tmdb movie with title [{}] year [{}] and providerId [{}]",
                title,
                year,
                providerId,
            )
            null
        }
    }

    override fun identifyTvShow(title: String, year: String?, providerId: String?): ExternalTvShow? {
        val tvShowDetails = providerId?.let {
            tmdbApi.findTvShowByTmdbId(it)
        } ?: tmdbApi.searchTvShow(title, year)?.results?.firstOrNull()?.id?.let {
            tmdbApi.findTvShowByTmdbId(it.toString())
        }

        return if (tvShowDetails != null) {
            // TODO map
            ExternalTvShow(name = tvShowDetails.name)
        } else {
            logger.warn(
                "Failed identifying tmdb tv show with title [{}] year [{}] and providerId [{}]",
                title,
                year,
                providerId,
            )
            null
        }
    }

    override fun findTvSeasonDetails(providerId: String, seasonNumber: Int): ExternalSeason? =
        tmdbApi.findTvShowSeasonDetails(providerId, seasonNumber)?.let {
            ExternalSeason(name = it.name)
        }

    override fun findTvEpisodeDetails(providerId: String, seasonNumber: Int, episodeNumber: Int): ExternalEpisode? =
        tmdbApi.findTvEpisodeDetails(providerId, seasonNumber, episodeNumber)?.let {
            ExternalEpisode(name = it.name)
        }
}
