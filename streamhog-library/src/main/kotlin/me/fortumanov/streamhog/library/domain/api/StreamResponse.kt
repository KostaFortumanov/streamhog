package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.MediaStreamType

data class StreamResponse(
    val id: Long,
    val title: String?,
    val language: String?,
    val default: Boolean,
    val forced: Boolean,
    val hearingImpaired: Boolean,
    val type: MediaStreamType,
    val displayLabel: String,
    val textStream: Boolean,
    val imageStream: Boolean,
)
