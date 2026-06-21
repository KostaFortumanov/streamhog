package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.LibraryType

data class RecentlyAddedSectionResponse(
    val libraryId: Long,
    val libraryTitle: String,
    val libraryType: LibraryType,
    val items: List<LibraryItemResponse>,
)
