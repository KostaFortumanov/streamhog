package me.fortumanov.streamhog.library.gpu

import me.fortumanov.streamhog.library.domain.api.GpuUsageResponse

interface GpuUsageProvider {

    val name: String

    fun isAvailable(): Boolean

    /**
     * Called every few seconds, so it has to be fast. Ids have to stay the same between calls and be unique among all
     * providers. Leaves out gpus that can't be read right now.
     */
    fun findUsage(): List<GpuUsageResponse>
}
