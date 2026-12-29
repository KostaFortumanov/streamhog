package me.fortumanov.streamhog.library.domain

import java.time.LocalDate

data class DailyWatchTime(
    val day: LocalDate,
    val mediaItemId: Long,
    val tvShowId: Long?,
    val title: String?,
    val watchedMillis: Long,
) {

    val titleId: String get() = tvShowId?.let { "tv-show-$it" } ?: "media-$mediaItemId"
}
