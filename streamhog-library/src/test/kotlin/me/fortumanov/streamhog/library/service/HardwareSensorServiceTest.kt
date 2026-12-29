package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.io.File

class HardwareSensorServiceTest : FunSpec({

    val service = HardwareSensorService(SensorFileReader())
    val root = tempdir()

    fun write(path: String, content: String) = File(root, path).apply { parentFile.mkdirs() }.writeText("$content\n")

    test("should only use the cpu sensor for the cpu temperature") {
        write("hwmon/hwmon0/name", "nvme")
        write("hwmon/hwmon0/temp1_input", "38850")
        write("hwmon/hwmon2/name", "k10temp")
        write("hwmon/hwmon2/temp1_input", "56375")

        service.findCpuTemperature(root.toPath().resolve("hwmon")) shouldBe 56
    }

    test("should read the available memory") {
        write("meminfo", "MemTotal: 16289024 kB\nMemFree: 3068252 kB\nMemAvailable:    5604700 kB")

        service.findAvailableMemory(root.toPath().resolve("meminfo")) shouldBe 5_604_700L * 1024
    }

    test("should have nothing on systems without these files") {
        val missing = root.toPath().resolve("missing")

        service.findCpuTemperature(missing).shouldBeNull()
        service.findAvailableMemory(missing).shouldBeNull()
    }
})
