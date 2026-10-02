package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.library.domain.LibraryType

data class LibraryResponse(
    val id: Long,
    val title: String,
    val slug: String,
    val type: LibraryType,
    val imageUrl: String?,
    val customImage: Boolean,
)
