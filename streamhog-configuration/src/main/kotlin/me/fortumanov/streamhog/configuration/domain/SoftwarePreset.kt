package me.fortumanov.streamhog.configuration.domain

enum class SoftwarePreset {
    ULTRAFAST,
    SUPERFAST,
    VERYFAST,
    FASTER,
    FAST,
    MEDIUM,
    SLOW,
    SLOWER,
    VERYSLOW;

    val ffmpegName: String
        get() = name.lowercase()
}
