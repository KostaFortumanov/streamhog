package me.fortumanov.streamhog.library.domain

import me.fortumanov.streamhog.library.domain.external.ExternalIds

data class IdentifyQuery(
    val title: String?,
    val year: String?,
    val externalIds: ExternalIds,
)
