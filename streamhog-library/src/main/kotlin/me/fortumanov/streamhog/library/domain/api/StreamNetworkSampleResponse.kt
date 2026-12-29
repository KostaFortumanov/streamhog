package me.fortumanov.streamhog.library.domain.api

data class StreamNetworkSampleResponse(
    val playbackId: String,
    val bitsPerSecond: Long,
)
