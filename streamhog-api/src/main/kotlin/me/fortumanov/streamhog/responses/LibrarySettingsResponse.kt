package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.library.domain.LibraryType
import java.time.LocalDateTime

data class LibrarySettingsResponse(
    val id: Long,
    val title: String,
    val slug: String,
    val type: LibraryType,
    val paths: List<String>,
    val imageUrl: String?,
    val dateLastRefreshed: LocalDateTime?,
)
