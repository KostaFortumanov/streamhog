package me.fortumanov.streamhog.library.event

import me.fortumanov.streamhog.library.domain.Episode
import me.fortumanov.streamhog.library.domain.external.ExternalImage

data class EpisodeSavedEvent(
    val episode: Episode,
    val externalImage: ExternalImage?,
)
