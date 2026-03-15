package me.fortumanov.streamhog.library.domain.external

import me.fortumanov.streamhog.library.domain.ExternalRatingType

data class ExternalRating(val rating: String, val ratingType: ExternalRatingType)
