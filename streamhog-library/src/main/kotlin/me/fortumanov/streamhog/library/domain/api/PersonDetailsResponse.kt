package me.fortumanov.streamhog.library.domain.api

import java.time.LocalDate
import java.time.Period

@Suppress("unused")
data class PersonDetailsResponse(
    val id: Long,
    val name: String,
    val overview: String?,
    val birthday: LocalDate?,
    val deathday: LocalDate?,
    val birthplace: String?,
    val imageUrl: String?,
    val movies: List<PersonLibraryItemResponse>,
    val tvShows: List<PersonLibraryItemResponse>,
    val credits: List<PersonCreditResponse>,
) {

    val age: Int?
        get() = birthday?.let { Period.between(it, deathday ?: LocalDate.now()).years }
}
