package me.fortumanov.streamhog.library.domain.api

data class NetworkUsageResponse(
    val historyMillis: Long,
    val samples: List<NetworkSampleResponse>,
)
