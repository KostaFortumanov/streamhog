package me.fortumanov.streamhog.library.domain.api

data class NetworkSampleResponse(
    val timeMillis: Long,
    val bitsPerSecond: Long,
    val streams: List<StreamNetworkSampleResponse>,
)
