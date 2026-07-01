package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.MediaItemType
import java.time.LocalDate

data class MediaCardItemResponse(
    val mediaItemId: Long,
    val type: MediaItemType,
    val title: String,
    val subtitle: String,
    val overview: String?,
    val releaseDate: LocalDate?,
    val duration: String,
    val progressPercentage: Int,
    val watched: Boolean,
    val imageUrl: String?,
    val tvShowId: Long?,
)
