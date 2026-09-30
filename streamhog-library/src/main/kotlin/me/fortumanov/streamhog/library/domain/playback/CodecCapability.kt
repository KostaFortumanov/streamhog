package me.fortumanov.streamhog.library.domain.playback

data class CodecCapability(
    val codec: String,
    val conditions: List<String> = emptyList(),
)
