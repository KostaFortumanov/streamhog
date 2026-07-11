package me.fortumanov.streamhog.library.domain.api

data class PersonLibraryItemResponse(
    val libraryItem: LibraryItemResponse,
    val role: String,
)
