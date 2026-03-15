package me.fortumanov.streamhog.library.domain.external

import java.time.LocalDate

data class ExternalSeason(
    val title: String,
    val overview: String?,
    val releaseDate: LocalDate?,
    val ratings: List<ExternalRating>,
    val posterImageUrl: String?,
)
