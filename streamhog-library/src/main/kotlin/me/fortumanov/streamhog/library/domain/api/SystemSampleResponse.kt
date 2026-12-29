package me.fortumanov.streamhog.library.domain.api

data class SystemSampleResponse(
    val timeMillis: Long,
    val cpu: CpuUsageResponse,
    val memory: MemoryUsageResponse,
    val gpus: List<GpuUsageResponse>,
)
