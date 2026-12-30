package me.fortumanov.streamhog.library.domain

import java.time.LocalDate

data class MetadataUpdate(
    val title: String,
    val sortTitle: String?,
    val originalTitle: String?,
    val overview: String?,
    val parentalRating: ParentalRating?,
    val releaseDate: LocalDate?,
    val status: TvShowStatus?,
    val lockedFields: Set<MetadataField>,
    val episodeOrder: EpisodeOrder?,
)
