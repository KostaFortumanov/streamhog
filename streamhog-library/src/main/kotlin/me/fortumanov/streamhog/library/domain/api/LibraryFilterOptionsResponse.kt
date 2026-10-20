package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.LibraryType

data class LibraryFilterOptionsResponse(
    val libraryType: LibraryType,
    val genres: List<String>,
    val parentalRatings: List<String>,
    val minYear: Int?,
    val maxYear: Int?,
)
