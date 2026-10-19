package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.TvShowStatus

data class TvShowDetailsResponse(
    val id: Long,
    val title: String,
    val overview: String?,
    val year: String?,
    val runtime: String?,
    val status: TvShowStatus?,
    val parentalRating: String?,
    val genres: List<String>,
    val backdropUrl: String?,
    val logoUrl: String?,
    val ratings: List<RatingResponse>,
    val nextUp: MediaCardItemResponse?,
    val remaining: String?,
    val watched: Boolean,
    val seasons: List<SeasonResponse>,
    val cast: List<CastResponse>,
)
