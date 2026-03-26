package me.fortumanov.streamhog.library.domain.external

import java.time.LocalDate

data class ExternalTvShow(
    val title: String,
    val originalTitle: String?,
    val parentalRating: String?,
    val releaseDate: LocalDate?,
    val runtime: String?,
    val genres: List<String>,
    val people: List<ExternalPerson>,
    val overview: String,
    val language: String,
    val ratings: List<ExternalRating>,
    val images: List<ExternalImage>,
    val keywords: List<String>,
    val externalIds: ExternalIds,
)
