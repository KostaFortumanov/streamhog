package me.fortumanov.streamhog.library.domain.api

data class MemoryUsageResponse(
    val usedBytes: Long,
    val totalBytes: Long,
)
