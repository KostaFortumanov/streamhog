package me.fortumanov.streamhog.library.domain.api

data class WatchStatisticsResponse(
    val watchedMillis: Long,
    val timeline: List<WatchTimeBucketResponse>,
    val titles: List<TitleWatchTimeResponse>,
    val users: List<UserWatchTimeResponse>,
)
