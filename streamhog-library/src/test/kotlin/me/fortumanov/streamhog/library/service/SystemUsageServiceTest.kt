package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.longs.shouldBeInRange
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.gpu.GpuUsageService
import org.springframework.context.ApplicationEventPublisher

class SystemUsageServiceTest : FunSpec({

    test("should measure this machine and drop samples older than the history") {
        val service = SystemUsageService(
            HardwareSensorService(SensorFileReader()),
            GpuUsageService(emptyList()),
            ApplicationEventPublisher { },
        )
        repeat(200) { service.sample(it * 5_000L) }

        val samples = service.findUsage().samples
        samples.size shouldBe 121
        samples.last().timeMillis shouldBe 995_000
        samples.forEach {
            it.cpu.percent shouldBeInRange 0..100
            it.memory.usedBytes shouldBeInRange 1..it.memory.totalBytes
        }
    }
})
