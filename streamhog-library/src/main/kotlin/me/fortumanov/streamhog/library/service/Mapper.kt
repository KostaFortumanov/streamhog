package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.formatDuration
import me.fortumanov.streamhog.commons.util.progress
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.api.CastResponse
import me.fortumanov.streamhog.library.domain.api.MediaCardItemResponse
import me.fortumanov.streamhog.library.domain.api.RatingResponse
import org.springframework.stereotype.Service
import kotlin.time.Duration.Companion.milliseconds

@Service
class Mapper(private val imageUrlService: ImageUrlService) {

    fun toMediaCardItemResponse(
        item: MediaItemWithWatchHistory,
        preferEpisodeThumbnail: Boolean = true,
    ) = with(item) {
        val title = when (type) {
            MediaItemType.EPISODE -> tvShowTitle
            MediaItemType.MOVIE -> movieTitle
        }.orEmpty()
        val subTitle = when (type) {
            MediaItemType.EPISODE -> {
                listOfNotNull(
                    episodeTitle,
                    episodeLabel(seasonNumber, episodeNumber, episodeEndNumber),
                ).joinToString(" - ")
            }

            MediaItemType.MOVIE -> releaseDate?.year?.toString().orEmpty()
        }
        val imageUrl = when (type) {
            MediaItemType.EPISODE -> {
                val episodeImageUrl = if (episodeId != null && episodeThumbnailId != null) {
                    imageUrlService.episodeImageUrl(episodeId, episodeThumbnailId)
                } else {
                    null
                }
                val tvShowImageUrl = if (tvShowId != null && tvShowThumbnailId != null) {
                    imageUrlService.tvShowImageUrl(tvShowId, tvShowThumbnailId)
                } else {
                    null
                }

                if (preferEpisodeThumbnail) {
                    episodeImageUrl ?: tvShowImageUrl
                } else {
                    tvShowImageUrl ?: episodeImageUrl
                }
            }

            MediaItemType.MOVIE -> if (movieId != null && movieThumbnailId != null) {
                imageUrlService.movieImageUrl(movieId, movieThumbnailId)
            } else {
                null
            }
        }

        MediaCardItemResponse(
            mediaItemId = mediaItemId,
            type = type,
            title = title,
            subtitle = subTitle,
            overview = overview,
            releaseDate = releaseDate,
            duration = formatDuration(durationMillis.milliseconds),
            progressPercentage = progress(durationMillis, positionMillis, continueWatching),
            watched = watched,
            imageUrl = imageUrl,
            tvShowId = tvShowId,
        )
    }

    fun remaining(item: MediaItemWithWatchHistory): String? =
        if (item.continueWatching) {
            (item.durationMillis - item.positionMillis)
                .takeIf { it > 0 }
                ?.let { formatDuration(it.milliseconds) }
        } else {
            null
        }

    fun toCastResponse(person: Person, character: String?) = CastResponse(
        personId = person.id,
        name = person.name,
        character = character,
        imageUrl = person.image?.id?.let {
            imageUrlService.personImageUrl(person.id, it)
        },
    )

    fun toRatingResponse(ratings: List<Rating>): List<RatingResponse> =
        ratings
            .sortedBy { it.type.ordinal }
            .map { RatingResponse(type = it.type, label = ratingLabel(it.type), value = it.rating) }

    fun toRatingResponse(ratings: ExternalRatings): List<RatingResponse> =
        ratings.entries
            .sortedBy { it.key.ordinal }
            .map { RatingResponse(type = it.key, label = ratingLabel(it.key), value = it.value) }

    private fun ratingLabel(type: ExternalRatingType): String = when (type) {
        ExternalRatingType.IMDB -> "IMDb"
        ExternalRatingType.ROTTEN_TOMATOES -> "Rotten Tomatoes"
        ExternalRatingType.META_CRITIC -> "Metacritic"
        ExternalRatingType.COMMUNITY -> "Community"
    }

    private fun episodeLabel(seasonNumber: Int?, episodeNumber: Int?, episodeEndNumber: Int?): String {
        fun pad(number: Int?) = number?.toString()?.padStart(2, '0')
        val range = episodeEndNumber?.let { "-E${pad(it)}" }.orEmpty()
        return "S${pad(seasonNumber)}E${pad(episodeNumber)}$range"
    }
}
