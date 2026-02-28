package me.fortumanov.streamhog.omdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ExternalEpisode
import me.fortumanov.streamhog.library.domain.ExternalMovie
import me.fortumanov.streamhog.library.domain.ExternalSeason
import me.fortumanov.streamhog.library.domain.ExternalTvShow
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.omdb.domain.OmdbItemResponse
import me.fortumanov.streamhog.omdb.domain.OmdbType
import me.fortumanov.streamhog.omdb.repository.OmdbApi
import org.springframework.stereotype.Service

@Service
class OmdbMetadataProvider(private val omdbApi: OmdbApi) : VideoMetadataProvider {

    private val logger = loggerFor<OmdbMetadataProvider>()

    override fun identifyMovie(title: String, year: String?, providerId: String?): ExternalMovie? =
        identify(title, year, providerId, OmdbType.MOVIE)?.let { ExternalMovie(name = it.title) }

    override fun identifyTvShow(
        title: String,
        year: String?,
        providerId: String?,
    ): ExternalTvShow? =
        identify(title, year, providerId, OmdbType.SERIES)?.let {
            ExternalTvShow(name = it.title)
        }

    override fun findTvSeasonDetails(
        providerId: String,
        seasonNumber: Int,
    ): ExternalSeason? = omdbApi.findTvSeasonDetails(providerId, seasonNumber)?.let {
        ExternalSeason(name = it.season.toString())
    }

    override fun findTvEpisodeDetails(
        providerId: String,
        seasonNumber: Int,
        episodeNumber: Int,
    ): ExternalEpisode? = omdbApi.findTvEpisodeDetails(providerId, seasonNumber, episodeNumber)?.let {
        ExternalEpisode(name = it.title)
    }

    private fun identify(title: String, year: String?, providerId: String?, type: OmdbType): OmdbItemResponse? =
        providerId?.let {
            omdbApi.findByImdbId(it)
        } ?: omdbApi.search(title, year, OmdbType.SERIES)?.search?.firstOrNull()?.imdbId?.let {
            omdbApi.findByImdbId(it)
        } ?: run {
            logger.warn(
                "Failed identifying omdb [{}] with title [{}] year [{}] and providerId [{}]",
                type,
                title,
                year,
                providerId,
            )
            null
        }
}
