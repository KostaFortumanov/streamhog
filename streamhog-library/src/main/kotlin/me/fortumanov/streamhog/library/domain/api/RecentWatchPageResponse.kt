package me.fortumanov.streamhog.library.domain.api

data class RecentWatchPageResponse(
    val items: List<RecentWatchResponse>,
    val page: Int,
    val pageSize: Int,
    val totalItems: Long,
)
