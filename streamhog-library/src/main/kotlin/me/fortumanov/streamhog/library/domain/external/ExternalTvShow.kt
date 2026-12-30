package me.fortumanov.streamhog.library.domain.external

import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.library.domain.TvShowStatus
import java.time.LocalDate

data class ExternalTvShow(
    val title: String,
    val originalTitle: String?,
    val parentalRating: ParentalRating?,
    val releaseDate: LocalDate?,
    val runtime: String?,
    val status: TvShowStatus?,
    val genres: List<String>,
    val people: List<ExternalPerson>,
    val overview: String,
    val language: String,
    val ratings: List<ExternalRating>,
    val images: List<ExternalImage>,
    val keywords: List<String>,
    val externalIds: ExternalIds,
    val episodeOrders: List<EpisodeOrder> = emptyList(),
)
