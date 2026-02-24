package me.fortumanov.streamhog.tmdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.VideoMetadataProvider
import me.fortumanov.streamhog.library.domain.ExternalTvShow
import me.fortumanov.streamhog.tmdb.repository.TmdbApi
import org.springframework.stereotype.Service

@Service
class TmdbMetadataProvider(private val tmdbApi: TmdbApi) : VideoMetadataProvider {

    private val logger = loggerFor<TmdbMetadataProvider>()

    override fun identifyTvShow(title: String, year: String?, providerId: String?): ExternalTvShow? {
        val tvShowDetails = providerId?.let {
            tmdbApi.findTvShowByProviderId(it)
        } ?: tmdbApi.searchTvShow(title, year)?.results?.firstOrNull()?.id?.let {
            tmdbApi.findTvShowByProviderId(it.toString())
        }

        return if (tvShowDetails != null) {
            // TODO map
            ExternalTvShow(name = tvShowDetails.name)
        } else {
            logger.warn(
                "Failed identifying TMDB TV show with title [{}] year [{}] and providerId [{}]",
                title,
                year,
                providerId,
            )
            null
        }
    }
}
