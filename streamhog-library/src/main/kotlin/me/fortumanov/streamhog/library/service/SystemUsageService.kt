package me.fortumanov.streamhog.library.service

import com.sun.management.OperatingSystemMXBean
import me.fortumanov.streamhog.library.domain.api.CpuUsageResponse
import me.fortumanov.streamhog.library.domain.api.MemoryUsageResponse
import me.fortumanov.streamhog.library.domain.api.SystemSampleResponse
import me.fortumanov.streamhog.library.domain.api.SystemUsageResponse
import me.fortumanov.streamhog.library.event.SystemSampledEvent
import me.fortumanov.streamhog.library.gpu.GpuUsageService
import org.springframework.context.ApplicationEventPublisher
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.lang.management.ManagementFactory
import java.time.Duration
import kotlin.math.roundToInt

@Service
class SystemUsageService(
    private val hardwareSensorService: HardwareSensorService,
    private val gpuUsageService: GpuUsageService,
    private val eventPublisher: ApplicationEventPublisher,
) {

    private val history = Duration.ofMinutes(10)
    private val operatingSystem = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean::class.java)
    private val samples = ArrayDeque<SystemSampleResponse>()

    fun findUsage(): SystemUsageResponse = synchronized(samples) {
        SystemUsageResponse(historyMillis = history.toMillis(), samples = samples.toList())
    }

    @Scheduled(initialDelay = 5_000, fixedRate = 5_000)
    fun sample() = sample(System.currentTimeMillis())

    fun sample(timeMillis: Long) {
        val sample = SystemSampleResponse(
            timeMillis = timeMillis,
            cpu = CpuUsageResponse(
                percent = (operatingSystem.cpuLoad.coerceIn(0.0, 1.0) * 100).roundToInt(),
                threads = operatingSystem.availableProcessors,
                temperatureCelsius = hardwareSensorService.findCpuTemperature(),
            ),
            memory = findMemory(),
            gpus = gpuUsageService.findUsage(),
        )
        synchronized(samples) {
            samples.addLast(sample)
            while (samples.first().timeMillis < timeMillis - history.toMillis()) {
                samples.removeFirst()
            }
        }
        eventPublisher.publishEvent(SystemSampledEvent(sample))
    }

    private fun findMemory(): MemoryUsageResponse {
        val total = operatingSystem.totalMemorySize
        val available = hardwareSensorService.findAvailableMemory() ?: operatingSystem.freeMemorySize
        return MemoryUsageResponse(usedBytes = (total - available).coerceIn(0, total), totalBytes = total)
    }
}
