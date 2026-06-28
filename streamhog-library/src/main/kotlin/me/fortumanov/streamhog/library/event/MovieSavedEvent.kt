package me.fortumanov.streamhog.library.event

import me.fortumanov.streamhog.library.domain.Movie
import me.fortumanov.streamhog.library.domain.external.ExternalImage

data class MovieSavedEvent(
    val movie: Movie,
    val externalImages: List<ExternalImage>?,
)
