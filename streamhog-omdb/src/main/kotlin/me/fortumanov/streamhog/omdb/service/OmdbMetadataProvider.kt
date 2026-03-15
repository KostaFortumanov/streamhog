package me.fortumanov.streamhog.omdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.ExternalRatingType
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.external.*
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.omdb.domain.OmdbItemResponse
import me.fortumanov.streamhog.omdb.domain.OmdbType
import me.fortumanov.streamhog.omdb.repository.OmdbApi
import org.springframework.stereotype.Service

@Service
class OmdbMetadataProvider(private val omdbApi: OmdbApi) : VideoMetadataProvider {

    private val logger = loggerFor<OmdbMetadataProvider>()

    override fun identifyMovie(title: String, year: String?, providerId: String?): ExternalMovie? =
        identify(title, year, providerId, OmdbType.MOVIE)?.let { response ->
            ExternalMovie(
                title = response.title,
                originalTitle = null,
                parentalRating = response.rated,
                releaseDate = response.released,
                runtime = response.runtime.ifNotNA(),
                genres = response.genre.ifNotNA()?.split(", ") ?: emptyList(),
                externalPeople = parsePeople(response),
                overview = response.plot,
                language = response.language,
                country = response.country,
                ratings = parseRatings(response),
                externalIds = listOf(ExternalId(response.imdbId, ExternalIdType.IMDB)),
                images = listOf(ExternalImage(response.poster, ImageType.POSTER)),
                keywords = emptyList(),
            )
        }

    override fun identifyTvShow(
        title: String,
        year: String?,
        providerId: String?,
    ): ExternalTvShow? = identify(title, year, providerId, OmdbType.SERIES)?.let { response ->
        ExternalTvShow(
            title = response.title,
            originalTitle = null,
            parentalRating = response.rated,
            releaseDate = response.released,
            runtime = response.runtime.ifNotNA(),
            genres = response.genre.ifNotNA()?.split(", ") ?: emptyList(),
            externalPeople = parsePeople(response),
            overview = response.plot,
            language = response.language,
            country = response.country,
            ratings = parseRatings(response),
            externalIds = listOf(ExternalId(response.imdbId, ExternalIdType.IMDB)),
            images = listOf(ExternalImage(response.poster, ImageType.POSTER)),
            keywords = emptyList(),
        )
    }

    override fun findTvSeasonDetails(
        providerId: String,
        seasonNumber: Int,
    ): ExternalSeason? = omdbApi.findTvSeasonDetails(providerId, seasonNumber)?.let {
        ExternalSeason(
            title = it.title,
            overview = null,
            releaseDate = it.episodes.minOfOrNull { episode -> episode.released },
            ratings = listOf(),
            posterImageUrl = null,
        )
    }

    override fun findTvEpisodeDetails(
        providerId: String,
        seasonNumber: Int,
        episodeNumber: Int,
    ): ExternalEpisode? = omdbApi.findTvEpisodeDetails(providerId, seasonNumber, episodeNumber)?.let {
        ExternalEpisode(
            title = it.title,
            overview = it.plot,
            releaseDate = it.released,
            externalIds = listOf(ExternalId(it.imdbId, ExternalIdType.IMDB)),
            ratings = parseRatings(it),
            imageUrl = it.poster,
            people = parsePeople(it),
        )
    }

    private fun identify(title: String, year: String?, providerId: String?, type: OmdbType): OmdbItemResponse? =
        providerId?.let {
            omdbApi.findByImdbId(it)
        } ?: omdbApi.search(title, year, type)?.search?.firstOrNull()?.imdbId?.let {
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

    private fun parsePeople(response: OmdbItemResponse): List<ExternalPerson> {
        val actors = response.actors.ifNotNA()?.split(", ")?.map {
            ExternalPerson(name = it, role = "Actor")
        } ?: emptyList()
        val crew = listOfNotNull(
            response.director.ifNotNA {
                ExternalPerson(name = it, role = "Director")
            },
            response.writer.ifNotNA {
                ExternalPerson(name = response.writer, role = "Writer")
            }
        )

        return actors + crew
    }

    private fun parseRatings(response: OmdbItemResponse): List<ExternalRating> =
        response.ratings.mapNotNull {
            when (it.source) {
                "Internet Movie Database" -> ExternalRatingType.IMDB
                "Rotten Tomatoes" -> ExternalRatingType.ROTTEN_TOMATOES
                "Metacritic" -> ExternalRatingType.META_CRITIC
                else -> null
            }?.let { ratingType ->
                ExternalRating(it.value, ratingType)
            }
        }

    private fun String.ifNotNA() = ifNotNA { it }

    private fun <T> String.ifNotNA(map: (String) -> T) =
        takeIf { it.isNotBlank() && it != "N/A" }?.let { map(it) }
}
