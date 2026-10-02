package me.fortumanov.streamhog.library.domain.external

import me.fortumanov.streamhog.library.domain.ImageType

data class ExternalImageCandidate(
    val url: String,
    val previewUrl: String,
    val type: ImageType,
    val width: Int?,
    val height: Int?,
    val language: String?,
    val source: String,
)
