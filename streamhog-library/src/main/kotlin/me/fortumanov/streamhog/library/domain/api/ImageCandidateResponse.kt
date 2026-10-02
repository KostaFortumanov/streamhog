package me.fortumanov.streamhog.library.domain.api

data class ImageCandidateResponse(
    val url: String,
    val previewUrl: String,
    val width: Int?,
    val height: Int?,
    val language: String?,
    val source: String,
)
