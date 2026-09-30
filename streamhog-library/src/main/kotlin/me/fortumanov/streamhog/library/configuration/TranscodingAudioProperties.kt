package me.fortumanov.streamhog.library.configuration

data class TranscodingAudioProperties(
    val encoder: String = "aac",
    val bitrate: String = "192k",
    val maxChannels: Int = 2,
)
