package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.LibraryType

data class PersonCreditResponse(
    val id: Long,
    val title: String,
    val libraryType: LibraryType,
    val year: String?,
    val role: String,
    val count: Long,
)
