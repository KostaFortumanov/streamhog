package me.fortumanov.streamhog.library.service

import org.springframework.stereotype.Service
import java.nio.file.Path
import kotlin.io.path.Path

@Service
class HardwareSensorService(private val sensorFileReader: SensorFileReader) {

    private val cpuSensors = setOf("k10temp", "zenpower", "coretemp")

    fun findCpuTemperature(hwmonDirectory: Path = Path("/sys/class/hwmon")): Int? =
        sensorFileReader.entries(hwmonDirectory)
            .filter { sensorFileReader.read(it.resolve("name")) in cpuSensors }
            .firstNotNullOfOrNull(sensorFileReader::readTemperature)

    fun findAvailableMemory(meminfo: Path = Path("/proc/meminfo")): Long? =
        sensorFileReader.read(meminfo)
            ?.lineSequence()
            ?.firstOrNull { it.startsWith("MemAvailable:") }
            ?.filter(Char::isDigit)
            ?.toLongOrNull()
            ?.let { it * 1024 }
}
