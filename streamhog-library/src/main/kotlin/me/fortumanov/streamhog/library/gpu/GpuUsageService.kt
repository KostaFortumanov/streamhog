package me.fortumanov.streamhog.library.gpu

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.api.GpuUsageResponse
import org.springframework.stereotype.Service

@Service
class GpuUsageService(private val providers: List<GpuUsageProvider>) {

    private val log = loggerFor<GpuUsageService>()

    private val available: List<GpuUsageProvider> by lazy {
        providers.filter(::isAvailable).also { found ->
            log.info("Gpu usage is read from: {}", found.joinToString { it.name }.ifEmpty { "none" })
        }
    }

    fun findUsage(): List<GpuUsageResponse> = available.flatMap(::findUsage)

    private fun isAvailable(provider: GpuUsageProvider): Boolean = try {
        provider.isAvailable()
    } catch (e: Exception) {
        log.warn("Can't check if gpu usage of [{}] is available", provider.name, e)
        false
    }

    private fun findUsage(provider: GpuUsageProvider): List<GpuUsageResponse> = try {
        provider.findUsage()
    } catch (e: Exception) {
        log.debug("Can't read gpu usage of [{}]", provider.name, e)
        emptyList()
    }
}
