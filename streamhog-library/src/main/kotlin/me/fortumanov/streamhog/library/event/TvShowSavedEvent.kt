package me.fortumanov.streamhog.library.event

import me.fortumanov.streamhog.library.domain.TvShow
import me.fortumanov.streamhog.library.domain.external.ExternalImage

data class TvShowSavedEvent(
    val tvShow: TvShow,
    val externalImages: List<ExternalImage>?,
)
