package me.fortumanov.streamhog.library.domain.external

import java.time.LocalDate

data class ExternalPersonDetails(
    val name: String,
    val overview: String?,
    val birthday: LocalDate?,
    val deathday: LocalDate?,
    val birthplace: String?,
    val imageUrl: String?,
    val externalIds: ExternalIds,
)
