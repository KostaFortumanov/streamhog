package me.fortumanov.streamhog.library.gpu

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.api.GpuUsageResponse
import me.fortumanov.streamhog.library.service.SensorFileReader
import java.io.File

class AmdLinuxGpuUsageProviderTest : FunSpec({

    val provider = AmdLinuxGpuUsageProvider(SensorFileReader())
    val root = tempdir()
    val drm = root.toPath().resolve("drm")

    fun write(path: String, content: String) = File(root, path).apply { parentFile.mkdirs() }.writeText("$content\n")

    test("should read gpus that report their usage") {
        write("drm/card1/device/gpu_busy_percent", "42")
        write("drm/card1/device/vcn_busy_percent", "17")
        write("drm/card1/device/mem_info_vram_used", "756625408")
        write("drm/card1/device/mem_info_vram_total", "17163091968")
        write("drm/card1/device/hwmon/hwmon1/temp1_input", "39000")
        write("drm/card1-DP-1/device/gpu_busy_percent", "99")
        write("drm/card2/device/vendor", "0x8086")
        write("drm/card3/device/gpu_busy_percent", "5")

        provider.isAvailable(drm) shouldBe true
        provider.findUsage(drm) shouldContainExactly listOf(
            GpuUsageResponse("card1", 42, 17, 756_625_408, 17_163_091_968, 39),
            GpuUsageResponse("card3", 5, null, null, null, null),
        )
    }

    test("should not be available without an amdgpu card") {
        write("intel/card0/device/vendor", "0x8086")

        provider.isAvailable(root.toPath().resolve("intel")) shouldBe false
        provider.isAvailable(root.toPath().resolve("missing")) shouldBe false
        provider.findUsage(root.toPath().resolve("missing")).shouldBeEmpty()
    }
})
