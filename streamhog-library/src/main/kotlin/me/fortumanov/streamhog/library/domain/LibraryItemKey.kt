package me.fortumanov.streamhog.library.domain

data class LibraryItemKey(
    val libraryType: LibraryType,
    val id: Long,
)
