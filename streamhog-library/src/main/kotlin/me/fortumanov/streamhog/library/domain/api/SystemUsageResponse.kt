package me.fortumanov.streamhog.library.domain.api

data class SystemUsageResponse(
    val historyMillis: Long,
    val samples: List<SystemSampleResponse>,
)
