package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.MediaItemType

data class MediaItemDetailsResponse(
    val mediaItemId: Long,
    val mediaItemType: MediaItemType,
    val title: String,
    val overview: String?,
    val duration: String,
    val remaining: String?,
    val progressPercentage: Int,
    val watched: Boolean,
    val parentalRating: String?,
    val year: String?,
    val genres: List<String>,
    val backdropUrl: String?,
    val logoUrl: String?,
    val ratings: List<RatingResponse>,
    val features: List<String>,
    val cast: List<CastResponse>,
    val guestStars: List<CastResponse> = emptyList(),
    val tvShowId: Long? = null,
    val tvShowTitle: String? = null,
    val seasonLabel: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeEndNumber: Int? = null,
    val nextUp: List<MediaCardItemResponse> = emptyList(),
)
