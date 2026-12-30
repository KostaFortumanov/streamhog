package me.fortumanov.streamhog.requests

import jakarta.validation.constraints.NotBlank
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.MetadataField
import me.fortumanov.streamhog.library.domain.MetadataUpdate
import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.library.domain.TvShowStatus
import java.time.LocalDate

data class ItemMetadataRequest(
    @NotBlank
    val title: String,
    val sortTitle: String?,
    val originalTitle: String?,
    val overview: String?,
    val parentalRating: ParentalRating?,
    val releaseDate: LocalDate?,
    val status: TvShowStatus?,
    val lockedFields: Set<MetadataField>,
    val episodeOrder: EpisodeOrder?,
) {

    fun toMetadataUpdate() = MetadataUpdate(
        title = title.trim(),
        sortTitle = sortTitle,
        originalTitle = originalTitle,
        overview = overview,
        parentalRating = parentalRating,
        releaseDate = releaseDate,
        status = status,
        lockedFields = lockedFields,
        episodeOrder = episodeOrder,
    )
}
