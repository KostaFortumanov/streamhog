package me.fortumanov.streamhog.requests

data class SubtitleDownloadRequest(
    val source: String,
    val fileId: String,
    val language: String? = null,
    val forced: Boolean = false,
    val hearingImpaired: Boolean = false,
)
