package me.fortumanov.streamhog.library.domain.api

data class ActivityMediaResponse(
    val mediaItemId: Long,
    val title: String,
    val subtitle: String?,
    val imageUrl: String?,
    val durationMillis: Long,
)
