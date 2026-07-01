package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.ExternalRatingType

data class RatingResponse(
    val type: ExternalRatingType,
    val label: String,
    val value: String,
)
