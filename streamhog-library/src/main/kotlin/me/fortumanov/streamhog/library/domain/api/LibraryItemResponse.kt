package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.LibraryType

data class LibraryItemResponse(
    val id: Long,
    val title: String,
    val libraryType: LibraryType,
    val year: String?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val logoUrl: String?,
    val playMediaItemId: Long?,
    val remainingItems: Long?,
    val formattedDuration: String,
    val progressPercentage: Int,
    val watched: Boolean,
    val ratings: List<RatingResponse>,
)
