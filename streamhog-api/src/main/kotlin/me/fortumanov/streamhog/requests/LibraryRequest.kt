package me.fortumanov.streamhog.requests

import me.fortumanov.streamhog.library.domain.LibraryType

data class LibraryRequest(
    val title: String,
    val type: LibraryType,
    val paths: List<String>,
)
