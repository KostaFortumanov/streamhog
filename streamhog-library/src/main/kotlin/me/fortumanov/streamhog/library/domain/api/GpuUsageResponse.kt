package me.fortumanov.streamhog.library.domain.api

data class GpuUsageResponse(
    val id: String,
    val percent: Int,
    /** The part that decodes and encodes video, not included in [percent]. */
    val videoEnginePercent: Int?,
    val memoryUsedBytes: Long?,
    val memoryTotalBytes: Long?,
    val temperatureCelsius: Int?,
)
