package me.fortumanov.streamhog.library.domain.api

import java.time.LocalDate

data class WatchTimeBucketResponse(
    val start: LocalDate,
    val watchedMillis: Long,
    val titles: List<WatchTimeBucketTitleResponse>,
)
