package me.fortumanov.streamhog.library.domain.external

data class ExternalSearchResult(
    val title: String,
    val originalTitle: String?,
    val year: Int?,
    val overview: String?,
    val posterUrl: String?,
    val externalIds: ExternalIds,
    val source: String,
)
