package me.fortumanov.streamhog.library.domain.api

data class CpuUsageResponse(
    val percent: Int,
    val threads: Int,
    val temperatureCelsius: Int?,
)
