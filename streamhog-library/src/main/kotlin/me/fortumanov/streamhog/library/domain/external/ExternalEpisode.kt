package me.fortumanov.streamhog.library.domain.external

import java.time.LocalDate

data class ExternalEpisode(
    val title: String,
    val overview: String?,
    val releaseDate: LocalDate?,
    val externalIds: List<ExternalId>,
    val ratings: List<ExternalRating>,
    val imageUrl: String?,
    val people: List<ExternalPerson>,
)
