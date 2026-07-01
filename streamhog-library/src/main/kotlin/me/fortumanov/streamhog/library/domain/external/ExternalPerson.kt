package me.fortumanov.streamhog.library.domain.external

import me.fortumanov.streamhog.library.domain.EpisodePersonType

data class ExternalPerson(
    val name: String,
    val role: String,
    val externalImage: ExternalImage? = null,
    val character: String? = null,
    val externalIds: ExternalIds = emptyMap(),
    val episodePersonType: EpisodePersonType = EpisodePersonType.MAIN_CAST,
    val order: Int = 0,
)
