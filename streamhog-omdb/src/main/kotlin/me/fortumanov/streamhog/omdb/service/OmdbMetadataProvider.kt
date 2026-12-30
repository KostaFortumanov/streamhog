package me.fortumanov.streamhog.omdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.library.domain.external.*
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.omdb.domain.OmdbItemResponse
import me.fortumanov.streamhog.omdb.domain.OmdbType
import me.fortumanov.streamhog.omdb.repository.OmdbApi
import org.springframework.stereotype.Service

@Service
class OmdbMetadataProvider(private val omdbApi: OmdbApi) : VideoMetadataProvider {

    override val name = ConfigKeys.Metadata.OMDB

    private val logger = loggerFor<OmdbMetadataProvider>()

    override fun isConfigured(): Boolean = omdbApi.isConfigured

    override fun identifyMovie(title: String, year: String?, externalIds: ExternalIds): ExternalMovie? =
        identify(title, year, externalIds[ExternalIdType.IMDB], OmdbType.MOVIE)?.let { response ->
            ExternalMovie(
                title = response.title,
                originalTitle = null,
                parentalRating = ParentalRating.fromLabel(response.rated),
                releaseDate = response.released,
                runtime = response.runtime.ifNotNA(),
                genres = response.genre.ifNotNA()?.split(", ") ?: emptyList(),
                people = parsePeople(response),
                overview = response.plot,
                language = response.language,
                ratings = parseRatings(response),
                externalIds = mapOf(ExternalIdType.IMDB to response.imdbId),
                images = listOf(ExternalImage(response.poster, ImageType.POSTER)),
                keywords = emptyList(),
            )
        }

    override fun identifyTvShow(
        title: String,
        year: String?,
        externalIds: ExternalIds,
    ): ExternalTvShow? = identify(title, year, externalIds[ExternalIdType.IMDB], OmdbType.SERIES)?.let { response ->
        ExternalTvShow(
            title = response.title,
            originalTitle = null,
            parentalRating = ParentalRating.fromLabel(response.rated),
            releaseDate = response.released,
            runtime = response.runtime.ifNotNA(),
            status = tvShowStatus(response.year),
            genres = response.genre.ifNotNA()?.split(", ") ?: emptyList(),
            people = parsePeople(response),
            overview = response.plot,
            language = response.language,
            ratings = parseRatings(response),
            externalIds = mapOf(ExternalIdType.IMDB to response.imdbId),
            images = listOf(ExternalImage(response.poster, ImageType.POSTER)),
            keywords = emptyList(),
        )
    }

    override fun searchMovies(query: IdentifyQuery): List<ExternalSearchResult> = search(query, OmdbType.MOVIE)

    override fun searchTvShows(query: IdentifyQuery): List<ExternalSearchResult> = search(query, OmdbType.SERIES)

    override fun findTvSeasonDetails(
        externalIds: ExternalIds,
        seasonNumber: Int,
        episodeOrder: EpisodeOrder,
    ): ExternalSeason? = imdbIdForAiredOrder(externalIds, episodeOrder)?.let { imdbId ->
        omdbApi.findTvSeasonDetails(imdbId, seasonNumber)?.let { (title, episodes) ->
            ExternalSeason(
                title = title,
                overview = null,
                releaseDate = episodes.minOfOrNull { episode -> episode.released },
                ratings = listOf(),
                image = null,
            )
        }
    }

    override fun findTvEpisodeDetails(
        externalIds: ExternalIds,
        seasonNumber: Int,
        episodeNumber: Int,
        episodeOrder: EpisodeOrder,
    ): ExternalEpisode? = imdbIdForAiredOrder(externalIds, episodeOrder)?.let { imdbId ->
        omdbApi.findTvEpisodeDetails(imdbId, seasonNumber, episodeNumber)?.let {
            ExternalEpisode(
                title = it.title,
                overview = it.plot,
                releaseDate = it.released,
                externalIds = mapOf(ExternalIdType.IMDB to it.imdbId),
                ratings = parseRatings(it),
                image = ExternalImage(url = it.poster, type = ImageType.THUMBNAIL),
                people = parsePeople(it),
            )
        }
    }

    override fun findPersonDetails(externalIds: ExternalIds): ExternalPersonDetails? = null

    override fun findImages(
        target: ImageTarget,
        type: ImageType,
        externalIds: ExternalIds,
        seasonNumber: Int?,
        episodeNumber: Int?,
        episodeOrder: EpisodeOrder,
    ): List<ExternalImageCandidate> {
        val imdbId = externalIds[ExternalIdType.IMDB] ?: return emptyList()
        val poster = when (target) {
            in listOf(ImageTarget.MOVIE, ImageTarget.TV_SHOW) if type == ImageType.POSTER ->
                omdbApi.findByImdbId(imdbId)?.poster

            ImageTarget.EPISODE if type == ImageType.THUMBNAIL && seasonNumber != null && episodeNumber != null &&
                    episodeOrder == EpisodeOrder.AIRED ->
                omdbApi.findTvEpisodeDetails(imdbId, seasonNumber, episodeNumber)?.poster

            else -> null
        }

        return listOfNotNull(
            poster?.ifNotNA()?.let {
                ExternalImageCandidate(
                    url = it,
                    previewUrl = it,
                    type = type,
                    width = null,
                    height = null,
                    language = null,
                    source = SOURCE,
                )
            }
        )
    }

    override fun imageHosts(): Set<String> = setOf("m.media-amazon.com", "ia.media-imdb.com")

    fun findRatings(externalIds: ExternalIds): List<ExternalRating> = externalIds[ExternalIdType.IMDB]?.let { imdbId ->
        omdbApi.findByImdbId(imdbId)?.let {
            parseRatings(it)
        }
    } ?: emptyList()

    private fun search(query: IdentifyQuery, type: OmdbType): List<ExternalSearchResult> {
        val imdbId = query.externalIds[ExternalIdType.IMDB]
        val title = query.title
        return when {
            imdbId != null -> listOfNotNull(
                omdbApi.findByImdbId(imdbId)?.takeIf { it.type == type.value }?.let {
                    searchResult(it.title, it.year, it.plot, it.poster, it.imdbId)
                }
            )

            query.externalIds.isNotEmpty() || title == null -> emptyList()

            else -> omdbApi.search(title, query.year, type)?.search.orEmpty().map {
                searchResult(it.title, it.year, null, it.poster, it.imdbId)
            }
        }
    }

    private fun searchResult(title: String, year: String, plot: String?, poster: String, imdbId: String) =
        ExternalSearchResult(
            title = title,
            originalTitle = null,
            year = year.take(4).toIntOrNull(),
            overview = plot?.ifNotNA(),
            posterUrl = poster.ifNotNA(),
            externalIds = mapOf(ExternalIdType.IMDB to imdbId),
            source = SOURCE,
        )

    private fun identify(title: String, year: String?, omdbId: String?, type: OmdbType): OmdbItemResponse? =
        omdbId?.let {
            omdbApi.findByImdbId(it)
        } ?: title.takeIf { it.isNotBlank() }
            ?.let { omdbApi.search(it, year, type) }?.search?.firstOrNull()?.imdbId?.let {
            omdbApi.findByImdbId(it)
        } ?: run {
            logger.warn(
                "Failed identifying omdb [{}] with title [{}] year [{}] and omdbId [{}]",
                type,
                title,
                year,
                omdbId,
            )
            null
        }

    private fun tvShowStatus(year: String): TvShowStatus? = when {
        year.trim().endsWith("–") -> TvShowStatus.CONTINUING
        year.contains("–") -> TvShowStatus.ENDED
        else -> null
    }

    // omdb only knows the aired order
    private fun imdbIdForAiredOrder(externalIds: ExternalIds, episodeOrder: EpisodeOrder): String? =
        externalIds[ExternalIdType.IMDB]?.takeIf { episodeOrder == EpisodeOrder.AIRED }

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
        response.ratings.mapNotNull { (source, value) ->
            when (source) {
                "Internet Movie Database" -> ExternalRating(value.removeSuffix("/10"), ExternalRatingType.IMDB)
                "Rotten Tomatoes" -> ExternalRating(value.removeSuffix("%"), ExternalRatingType.ROTTEN_TOMATOES)
                "Metacritic" -> ExternalRating(value.removeSuffix("/100"), ExternalRatingType.META_CRITIC)
                else -> null
            }
        }

    private fun String.ifNotNA() = ifNotNA { it }

    private fun <T> String.ifNotNA(map: (String) -> T) =
        takeIf { it.isNotBlank() && it != "N/A" }?.let { map(it) }

    companion object {

        private const val SOURCE = "OMDB"
    }
}
