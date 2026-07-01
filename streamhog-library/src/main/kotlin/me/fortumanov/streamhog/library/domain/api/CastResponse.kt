package me.fortumanov.streamhog.library.domain.api

data class CastResponse(
    val personId: Long,
    val name: String,
    val character: String?,
    val imageUrl: String?,
)
