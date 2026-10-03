package me.fortumanov.streamhog.configuration.domain

enum class HardwareAcceleration(val encoder: String) {

    NONE("libx264"),
    VAAPI("h264_vaapi"),
}
