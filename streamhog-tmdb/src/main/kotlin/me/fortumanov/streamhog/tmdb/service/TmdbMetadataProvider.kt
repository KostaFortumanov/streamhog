package me.fortumanov.streamhog.tmdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.ExternalRatingType
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.external.*
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import me.fortumanov.streamhog.tmdb.domain.*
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
            val productionCountry = movieDetails.productionCountries.firstOrNull()
            ExternalMovie(
                title = movieDetails.title,
                originalTitle = movieDetails.originalTitle,
                parentalRating = releaseDateCertification(movieDetails.releaseDates.results, productionCountry),
                releaseDate = movieDetails.releaseDate,
                runtime = movieDetails.runtime.toString(),
                genres = movieDetails.genres.map { it.name },
                externalPeople = parsePeople(movieDetails.credits),
                overview = movieDetails.overview,
                language = movieDetails.originalLanguage,
                country = productionCountry?.name,
                ratings = ratings(movieDetails.voteAverage),
                externalIds = parseExternalIds(movieDetails),
                images = parseImages(movieDetails.images),
                keywords = movieDetails.keywords.keywords.map { it.name },
            )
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
            val productionCountry = tvShowDetails.productionCountries.firstOrNull()
            // TODO status ongoing, ended, etc...
            ExternalTvShow(
                title = tvShowDetails.name,
                originalTitle = tvShowDetails.originalName,
                parentalRating = contentRating(tvShowDetails.contentRatings.results, productionCountry),
                releaseDate = tvShowDetails.firstAirDate,
                runtime = tvShowDetails.episodeRunTime.firstOrNull()?.toString(),
                genres = tvShowDetails.genres.map { it.name },
                externalPeople = parsePeople(tvShowDetails.credits),
                overview = tvShowDetails.overview,
                language = tvShowDetails.originalLanguage,
                country = productionCountry?.name,
                ratings = ratings(tvShowDetails.voteAverage),
                images = parseImages(tvShowDetails.images),
                keywords = tvShowDetails.keywords.results.map { it.name },
                externalIds = parseExternalIds(tvShowDetails),
            )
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
            ExternalSeason(
                title = it.name,
                overview = it.overview,
                releaseDate = it.airDate,
                ratings = ratings(it.voteAverage),
                posterImageUrl = it.imageUrl,
            )
        }

    override fun findTvEpisodeDetails(providerId: String, seasonNumber: Int, episodeNumber: Int): ExternalEpisode? =
        tmdbApi.findTvEpisodeDetails(providerId, seasonNumber, episodeNumber)?.let {
            ExternalEpisode(
                title = it.name,
                overview = it.overview,
                releaseDate = it.airDate,
                externalIds = parseExternalIds(it),
                ratings = ratings(it.voteAverage),
                imageUrl = it.imageUrl,
                people = parsePeople(it.credits),
            )
        }

    private fun parsePeople(credits: TmdbCredits): List<ExternalPerson> {
        val cast = credits.cast.map {
            ExternalPerson(name = it.name, role = "Actor", imageUrl = it.url, character = it.character)
        }
        val crew = credits.crew.map {
            ExternalPerson(name = it.name, role = it.job, imageUrl = it.url)
        }

        return cast + crew
    }

    private fun parseImages(tmdbImages: TmdbImages): List<ExternalImage> {
        val poster = tmdbImages.posters.firstOrNull()
        val backdrop = tmdbImages.backdrops.firstOrNull { it.iso31661 == null } ?: tmdbImages.backdrops.firstOrNull()
        val thumbnail = tmdbImages.backdrops.firstOrNull { it.iso31661 != null } ?: tmdbImages.backdrops.firstOrNull()
        val logo = tmdbImages.logos.firstOrNull()

        return listOfNotNull(
            poster?.let { ExternalImage(url = it.url, type = ImageType.POSTER) },
            backdrop?.let { ExternalImage(url = it.url, type = ImageType.BACKDROP) },
            thumbnail?.let { ExternalImage(url = it.url, type = ImageType.THUMBNAIL) },
            logo?.let { ExternalImage(url = it.url, type = ImageType.LOGO) },
        )
    }

    private fun releaseDateCertification(
        releaseDates: List<TmdbReleaseDates>,
        productionCountry: TmdbProductionCountry?,
    ): String? {
        val iso31661 = productionCountry?.iso31661
        val countryReleaseDate = releaseDates.find { it.iso31661 == "US" }
            ?: releaseDates.find { it.iso31661 == iso31661 }

        return countryReleaseDate?.releaseDates?.firstNotNullOfOrNull { it.certification }
    }

    private fun contentRating(
        contentRating: List<TmdbContentRating>,
        productionCountry: TmdbProductionCountry?,
    ): String? {
        val iso31661 = productionCountry?.iso31661
        val countryContentRating = contentRating.find { it.iso31661 == "US" }
            ?: contentRating.find { it.iso31661 == iso31661 }

        return countryContentRating?.rating
    }

    private fun parseExternalIds(ids: TmdbIds): List<ExternalId> = listOfNotNull(
        ExternalId(ids.id.toString(), ExternalIdType.TMDB),
        ids.imdbId?.let { ExternalId(it, ExternalIdType.IMDB) },
    )

    private fun ratings(voteAverage: Double) = listOf(
        ExternalRating(
            rating = voteAverage.toString(),
            ratingType = ExternalRatingType.COMMUNITY
        )
    )
}
