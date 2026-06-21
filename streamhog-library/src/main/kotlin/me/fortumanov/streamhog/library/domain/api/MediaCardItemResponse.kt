package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.MediaItemType

data class MediaCardItemResponse(
    val mediaItemId: Long,
    val type: MediaItemType,
    val title: String,
    val subtitle: String,
    val progressPercentage: Int,
    val watched: Boolean,
    val imageUrl: String?,
    val tvShowId: Long?,
)
