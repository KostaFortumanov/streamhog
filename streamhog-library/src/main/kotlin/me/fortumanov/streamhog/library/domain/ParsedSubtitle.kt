package me.fortumanov.streamhog.library.domain

data class ParsedSubtitle(
    val default: Boolean,
    val forced: Boolean,
    val hearingImpaired: Boolean,
    val language: String?,
    val title: String?,
)
