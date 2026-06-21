package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.MediaStreamType

data class StreamResponse(
    val index: Int,
    val title: String?,
    val language: String?,
    val default: Boolean,
    val forced: Boolean,
    val hearingImpaired: Boolean,
    val type: MediaStreamType,
)
