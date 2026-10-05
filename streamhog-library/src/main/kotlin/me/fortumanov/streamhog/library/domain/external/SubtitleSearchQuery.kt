package me.fortumanov.streamhog.library.domain.external

data class SubtitleSearchQuery(
    val hash: String?,
    val externalIds: ExternalIds,
    val parentExternalIds: ExternalIds,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val languages: List<String>,
    val query: String?,
)
