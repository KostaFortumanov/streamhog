package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.MetadataField
import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.library.domain.TvShowStatus
import java.time.LocalDate

data class ItemMetadataResponse(
    val fields: Set<MetadataField>,
    val title: String,
    val sortTitle: String?,
    val originalTitle: String?,
    val overview: String?,
    val parentalRating: ParentalRating?,
    val releaseDate: LocalDate?,
    val status: TvShowStatus?,
    val lockedFields: Set<MetadataField>,
    val episodeOrder: EpisodeOrder?,
    val episodeOrders: List<EpisodeOrder>,
)
