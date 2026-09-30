package me.fortumanov.streamhog.library.domain.playback

data class ClientCapabilities(
    val containers: List<String> = emptyList(),
    val videoCodecs: List<CodecCapability> = emptyList(),
    val audioCodecs: List<CodecCapability> = emptyList(),
    val maxBitrate: Long? = null,
    val hls: Boolean = false,
)
