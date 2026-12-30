package me.fortumanov.streamhog.tmdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import me.fortumanov.streamhog.configuration.service.MetadataConfiguration
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.library.domain.external.*
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.omdb.service.OmdbMetadataProvider
import me.fortumanov.streamhog.tmdb.domain.*
import me.fortumanov.streamhog.tmdb.repository.TmdbApi
import org.springframework.stereotype.Service
import java.time.LocalDate

@Service
class TmdbMetadataProvider(
    private val tmdbApi: TmdbApi,
    private val omdbMetadataProvider: OmdbMetadataProvider,
    private val metadataConfiguration: MetadataConfiguration,
    private val episodeGroupResolver: TmdbEpisodeGroupResolver,
) : VideoMetadataProvider {

    override val name = ConfigKeys.Metadata.TMDB

    private val logger = loggerFor<TmdbMetadataProvider>()

    override fun isConfigured(): Boolean = tmdbApi.isConfigured

    override fun identifyMovie(title: String, year: String?, externalIds: ExternalIds): ExternalMovie? {
        val tmdbId = externalIds[ExternalIdType.TMDB]
        val movieDetails = tmdbId?.let {
            tmdbApi.findMovieByTmdbId(it)
        } ?: externalIds[ExternalIdType.IMDB]?.let {
            tmdbApi.findByImdbId(it)?.movieResults?.firstOrNull()
        }?.let {
            tmdbApi.findMovieByTmdbId(it.id.toString())
        } ?: searchMovie(title, year)?.id?.let {
            tmdbApi.findMovieByTmdbId(it.toString())
        }

        return if (movieDetails != null) {
            val parsedExternalIds = parseExternalIds(movieDetails)
            ExternalMovie(
                title = movieDetails.title,
                originalTitle = movieDetails.originalTitle,
                parentalRating = movieDetails.releaseDates.results.find { it.iso31661 == "US" }
                    ?.releaseDates?.firstNotNullOfOrNull { ParentalRating.fromLabel(it.certification) },
                releaseDate = movieDetails.releaseDate,
                runtime = movieDetails.runtime.toString(),
                genres = movieDetails.genres.map { it.name },
                people = parsePeople(movieDetails.credits),
                overview = movieDetails.overview,
                language = movieDetails.originalLanguage,
                ratings = ratings(movieDetails.voteAverage, parsedExternalIds),
                externalIds = parsedExternalIds,
                images = parseImages(movieDetails.images),
                keywords = movieDetails.keywords.keywords.map { it.name },
            )
        } else {
            logger.warn(
                "Failed identifying tmdb movie with title [{}] year [{}] and tmdbId [{}]",
                title,
                year,
                tmdbId,
            )
            null
        }
    }

    override fun identifyTvShow(title: String, year: String?, externalIds: ExternalIds): ExternalTvShow? {
        val tmdbId = externalIds[ExternalIdType.TMDB]
        val tvShowDetails = tmdbId?.let {
            tmdbApi.findTvShowByTmdbId(it)
        } ?: externalIds[ExternalIdType.IMDB]?.let {
            tmdbApi.findByImdbId(it)?.tvResults?.firstOrNull()
        }?.let {
            tmdbApi.findTvShowByTmdbId(it.id.toString())
        } ?: searchTvShow(title, year)?.id?.let {
            tmdbApi.findTvShowByTmdbId(it.toString())
        }

        return if (tvShowDetails != null) {
            val parsedExternalIds = parseExternalIds(tvShowDetails)
            ExternalTvShow(
                title = tvShowDetails.name,
                originalTitle = tvShowDetails.originalName,
                parentalRating = ParentalRating.fromLabel(
                    tvShowDetails.contentRatings.results.find { it.iso31661 == "US" }?.rating,
                ),
                releaseDate = tvShowDetails.firstAirDate,
                runtime = tvShowDetails.episodeRunTime.firstOrNull()?.toString(),
                status = tvShowStatus(tvShowDetails.status),
                genres = tvShowDetails.genres.map { it.name },
                people = parsePeople(tvShowDetails.credits),
                overview = tvShowDetails.overview,
                language = tvShowDetails.originalLanguage,
                ratings = ratings(tvShowDetails.voteAverage, parsedExternalIds),
                images = parseImages(tvShowDetails.images),
                keywords = tvShowDetails.keywords.results.map { it.name },
                externalIds = parsedExternalIds,
                episodeOrders = episodeGroupResolver.episodeOrders(tvShowDetails.episodeGroups.results),
            )
        } else {
            logger.warn(
                "Failed identifying tmdb tv show with title [{}] year [{}] and tmdbId [{}]",
                title,
                year,
                tmdbId,
            )
            null
        }
    }

    override fun searchMovies(query: IdentifyQuery): List<ExternalSearchResult> {
        val byId = listOfNotNull(
            query.externalIds[ExternalIdType.TMDB]?.let { tmdbApi.findMovieByTmdbId(it) }?.let {
                searchResult(it.title, it.originalTitle, it.releaseDate, it.overview, it.posterPath, parseExternalIds(it))
            }
        ) + query.externalIds[ExternalIdType.IMDB]?.let { imdbId ->
            tmdbApi.findByImdbId(imdbId)?.movieResults?.map { movieSearchResult(it, imdbId) }
        }.orEmpty()

        return if (query.externalIds.isNotEmpty()) {
            byId.distinctBy { it.externalIds[ExternalIdType.TMDB] }
        } else {
            query.title?.let { tmdbApi.searchMovie(it, query.year)?.results }.orEmpty()
                .take(MAX_SEARCH_RESULTS)
                .map { movieSearchResult(it) }
        }
    }

    override fun searchTvShows(query: IdentifyQuery): List<ExternalSearchResult> {
        val byId = listOfNotNull(
            query.externalIds[ExternalIdType.TMDB]?.let { tmdbApi.findTvShowByTmdbId(it) }?.let {
                searchResult(it.name, it.originalName, it.firstAirDate, it.overview, it.posterPath, parseExternalIds(it))
            }
        ) + query.externalIds[ExternalIdType.IMDB]?.let { imdbId ->
            tmdbApi.findByImdbId(imdbId)?.tvResults?.map { tvShowSearchResult(it, imdbId) }
        }.orEmpty()

        return if (query.externalIds.isNotEmpty()) {
            byId.distinctBy { it.externalIds[ExternalIdType.TMDB] }
        } else {
            query.title?.let { tmdbApi.searchTvShow(it, query.year)?.results }.orEmpty()
                .take(MAX_SEARCH_RESULTS)
                .map { tvShowSearchResult(it) }
        }
    }

    override fun findTvSeasonDetails(
        externalIds: ExternalIds,
        seasonNumber: Int,
        episodeOrder: EpisodeOrder,
    ): ExternalSeason? = externalIds[ExternalIdType.TMDB]?.let { tmdbId ->
        if (episodeOrder != EpisodeOrder.AIRED) {
            return@let episodeGroupResolver.resolveSeason(tmdbId, episodeOrder, seasonNumber)?.let {
                ExternalSeason(
                    title = it.name,
                    overview = null,
                    releaseDate = it.episodes.minByOrNull { episode -> episode.order }?.airDate,
                    ratings = emptyList(),
                    image = null,
                )
            }
        }

        tmdbApi.findTvShowSeasonDetails(tmdbId, seasonNumber)?.let {
            ExternalSeason(
                title = it.name,
                overview = it.overview,
                releaseDate = it.airDate,
                ratings = ratings(it.voteAverage),
                image = it.imageUrl?.let { url -> ExternalImage(url = url, type = ImageType.POSTER) },
            )
        }
    }

    override fun findTvEpisodeDetails(
        externalIds: ExternalIds,
        seasonNumber: Int,
        episodeNumber: Int,
        episodeOrder: EpisodeOrder,
    ): ExternalEpisode? = externalIds[ExternalIdType.TMDB]?.let { tmdbId ->
        val aired = airedEpisode(tmdbId, seasonNumber, episodeNumber, episodeOrder) ?: return@let null
        tmdbApi.findTvEpisodeDetails(tmdbId, aired.first, aired.second)?.let {
            val images = parseImages(it.images)
            val parsedExternalIds = parseExternalIds(it)
            ExternalEpisode(
                title = it.name,
                overview = it.overview,
                releaseDate = it.airDate,
                externalIds = parsedExternalIds,
                ratings = ratings(it.voteAverage, parsedExternalIds),
                image = images.find { image -> image.type == ImageType.THUMBNAIL }
                    ?: it.imageUrl?.let { url -> ExternalImage(url = url, type = ImageType.THUMBNAIL) },
                people = parsePeople(it.credits),
            )
        }
    }

    override fun findPersonDetails(
        externalIds: ExternalIds,
    ): ExternalPersonDetails? = externalIds[ExternalIdType.TMDB]?.let { tmdbId ->
        tmdbApi.findPersonDetails(tmdbId)?.let {
            ExternalPersonDetails(
                name = it.name,
                overview = it.biography,
                birthday = it.birthday,
                deathday = it.deathday,
                imageUrl = it.url,
                birthplace = it.placeOfBirth,
                externalIds = parseExternalIds(it),
            )
        }
    }

    override fun findImages(
        target: ImageTarget,
        type: ImageType,
        externalIds: ExternalIds,
        seasonNumber: Int?,
        episodeNumber: Int?,
        episodeOrder: EpisodeOrder,
    ): List<ExternalImageCandidate> {
        val tmdbId = externalIds[ExternalIdType.TMDB] ?: return emptyList()
        val images = when (target) {
            ImageTarget.MOVIE -> tmdbApi.findMovieImages(tmdbId)
            ImageTarget.TV_SHOW -> tmdbApi.findTvShowImages(tmdbId)
            ImageTarget.SEASON -> seasonNumber?.takeIf { episodeOrder == EpisodeOrder.AIRED }?.let {
                tmdbApi.findTvSeasonImages(tmdbId, it)
            }

            ImageTarget.EPISODE -> if (seasonNumber != null && episodeNumber != null) {
                airedEpisode(tmdbId, seasonNumber, episodeNumber, episodeOrder)?.let {
                    tmdbApi.findTvEpisodeImages(tmdbId, it.first, it.second)
                }
            } else {
                null
            }
        } ?: return emptyList()

        val candidates = when (type) {
            ImageType.POSTER -> images.posters
            ImageType.BACKDROP -> images.backdrops.sortedBy { it.iso6391 != null }
            ImageType.THUMBNAIL -> if (target == ImageTarget.EPISODE) {
                images.stills
            } else {
                images.backdrops.sortedBy { it.iso6391 == null }
            }

            ImageType.LOGO -> images.logos
        }

        return candidates.map { toImageCandidate(it, type) }
    }

    override fun imageHosts(): Set<String> = setOf(TmdbUrls.IMAGE_HOST)

    private fun toImageCandidate(image: TmdbImage, type: ImageType) = ExternalImageCandidate(
        url = image.url,
        previewUrl = image.previewUrl,
        type = type,
        width = image.width,
        height = image.height,
        language = image.iso6391,
        source = SOURCE,
    )

    private fun movieSearchResult(movie: TmdbMovie, imdbId: String? = null) = searchResult(
        title = movie.title,
        originalTitle = movie.originalTitle,
        releaseDate = movie.releaseDate,
        overview = movie.overview,
        posterPath = movie.posterPath,
        externalIds = searchExternalIds(movie.id, imdbId),
    )

    private fun tvShowSearchResult(tvShow: TmdbTvShow, imdbId: String? = null) = searchResult(
        title = tvShow.name,
        originalTitle = tvShow.originalName,
        releaseDate = tvShow.firstAirDate,
        overview = tvShow.overview,
        posterPath = tvShow.posterPath,
        externalIds = searchExternalIds(tvShow.id, imdbId),
    )

    private fun searchExternalIds(tmdbId: Int, imdbId: String?): ExternalIds = listOfNotNull(
        ExternalIdType.TMDB to tmdbId.toString(),
        imdbId?.let { ExternalIdType.IMDB to it },
    ).toMap()

    private fun searchResult(
        title: String,
        originalTitle: String?,
        releaseDate: LocalDate?,
        overview: String?,
        posterPath: String?,
        externalIds: ExternalIds,
    ) = ExternalSearchResult(
        title = title,
        originalTitle = originalTitle?.takeIf { it != title },
        year = releaseDate?.year,
        overview = overview?.ifBlank { null },
        posterUrl = posterPath?.let { "${TmdbUrls.PREVIEW_IMAGE_URL}$it" },
        externalIds = externalIds,
        source = SOURCE,
    )

    private fun parsePeople(credits: TmdbCredits): List<ExternalPerson> {
        val cast = parseCast(credits.cast, EpisodePersonType.MAIN_CAST)
        val guestStars = parseCast(credits.guestStars, EpisodePersonType.GUEST_STAR)
        val crew = credits.crew
            .filter { it.job in listOf("Director", "Writer", "Producer") }
            .mapIndexedNotNull { index, it ->
                it.name?.let { name ->
                    ExternalPerson(
                        name = name,
                        role = it.job,
                        externalImage = it.url?.let { url -> ExternalImage(url = url, type = ImageType.POSTER) },
                        externalIds = it.id,
                        order = index + cast.size,
                    )
                }
            }.take(15)

        return (cast + guestStars + crew).distinctBy { it.name to (it.character ?: it.role) }
    }

    private fun parseCast(cast: List<TmdbCast>, episodePersonType: EpisodePersonType): List<ExternalPerson> =
        cast.mapIndexedNotNull { index, it ->
            it.name?.let { name ->
                ExternalPerson(
                    name = name,
                    role = "Actor",
                    externalImage = it.url?.let { url -> ExternalImage(url = url, type = ImageType.POSTER) },
                    character = it.character,
                    externalIds = it.id,
                    episodePersonType = episodePersonType,
                    order = index,
                )
            }
        }.take(15)

    private fun parseImages(tmdbImages: TmdbImages): List<ExternalImage> {
        val poster = tmdbImages.posters.firstOrNull { it.iso31661 != null } ?: tmdbImages.posters.firstOrNull()
        val backdrop = tmdbImages.backdrops.firstOrNull { it.iso31661 == null } ?: tmdbImages.backdrops.firstOrNull()
        val thumbnail = tmdbImages.backdrops.firstOrNull { it.iso31661 != null } ?: tmdbImages.backdrops.firstOrNull()
        val logo = tmdbImages.logos.firstOrNull { it.iso31661 != null } ?: tmdbImages.logos.firstOrNull()
        val still = tmdbImages.stills.firstOrNull { it.iso31661 != null } ?: tmdbImages.stills.firstOrNull()

        return listOfNotNull(
            poster?.let { ExternalImage(url = it.url, type = ImageType.POSTER) },
            backdrop?.let { ExternalImage(url = it.url, type = ImageType.BACKDROP) },
            thumbnail?.let { ExternalImage(url = it.url, type = ImageType.THUMBNAIL) },
            logo?.let { ExternalImage(url = it.url, type = ImageType.LOGO) },
            still?.let { ExternalImage(url = it.url, type = ImageType.THUMBNAIL) },
        )
    }

    private fun airedEpisode(
        tmdbId: String,
        seasonNumber: Int,
        episodeNumber: Int,
        episodeOrder: EpisodeOrder,
    ): Pair<Int, Int>? = if (episodeOrder == EpisodeOrder.AIRED) {
        seasonNumber to episodeNumber
    } else {
        episodeGroupResolver.resolveEpisode(tmdbId, episodeOrder, seasonNumber, episodeNumber)?.let {
            it.seasonNumber to it.episodeNumber
        }
    }

    private fun tvShowStatus(status: String?): TvShowStatus? = when (status) {
        "Returning Series" -> TvShowStatus.CONTINUING
        "Ended" -> TvShowStatus.ENDED
        "Canceled" -> TvShowStatus.CANCELED
        "In Production", "Planned", "Pilot" -> TvShowStatus.UPCOMING
        else -> null
    }

    private fun parseExternalIds(ids: TmdbIds): ExternalIds = listOfNotNull(
        ExternalIdType.TMDB to ids.id.toString(),
        ids.imdbId?.let { ExternalIdType.IMDB to it },
    ).toMap()

    private fun ratings(voteAverage: Double, externalIds: ExternalIds = emptyMap()): List<ExternalRating> = listOf(
        ExternalRating(
            rating = String.format("%.1f", voteAverage),
            ratingType = ExternalRatingType.COMMUNITY
        ),
    ) + if (metadataConfiguration.combineOmdbRatings && omdbMetadataProvider.isConfigured()) {
        omdbMetadataProvider.findRatings(externalIds)
    } else {
        emptyList()
    }

    private fun searchMovie(query: String, year: String?) = if (query.isBlank()) null else year?.let {
        tmdbApi.searchMovie(query, year)?.results?.firstOrNull()
    } ?: tmdbApi.searchMovie(query)?.results?.firstOrNull()

    private fun searchTvShow(query: String, year: String?) = if (query.isBlank()) null else year?.let {
        tmdbApi.searchTvShow(query, year)?.results?.firstOrNull()
    } ?: tmdbApi.searchTvShow(query)?.results?.firstOrNull()

    companion object {

        private const val SOURCE = "TMDB"
        private const val MAX_SEARCH_RESULTS = 10
    }
}
