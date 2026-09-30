package me.fortumanov.streamhog.library.domain.playback

enum class TranscodeReason {
    CONTAINER_NOT_SUPPORTED,
    VIDEO_CODEC_NOT_SUPPORTED,
    AUDIO_CODEC_NOT_SUPPORTED,
    BITRATE_TOO_HIGH,
    AUDIO_TRACK_NOT_DEFAULT,
    SUBTITLE_BURN_IN,
}
