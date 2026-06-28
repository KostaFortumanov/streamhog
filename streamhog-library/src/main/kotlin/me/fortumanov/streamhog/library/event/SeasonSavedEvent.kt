package me.fortumanov.streamhog.library.event

import me.fortumanov.streamhog.library.domain.Season
import me.fortumanov.streamhog.library.domain.external.ExternalImage

data class SeasonSavedEvent(
    val season: Season,
    val externalImage: ExternalImage?,
)
