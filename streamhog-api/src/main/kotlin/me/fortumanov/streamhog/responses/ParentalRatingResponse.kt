package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.library.domain.ParentalRating

data class ParentalRatingResponse(
    val value: ParentalRating,
    val label: String,
    val age: Int,
)
