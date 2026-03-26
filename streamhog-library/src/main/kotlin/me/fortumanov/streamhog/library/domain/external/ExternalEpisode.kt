package me.fortumanov.streamhog.library.domain.external

import java.time.LocalDate

data class ExternalEpisode(
    val title: String,
    val overview: String?,
    val releaseDate: LocalDate?,
    val externalIds: ExternalIds,
    val ratings: List<ExternalRating>,
    val image: ExternalImage?,
    val people: List<ExternalPerson>,
)
