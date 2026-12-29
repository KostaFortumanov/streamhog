package me.fortumanov.streamhog.library.gpu

import me.fortumanov.streamhog.library.domain.api.GpuUsageResponse
import me.fortumanov.streamhog.library.service.SensorFileReader
import org.springframework.stereotype.Component
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.name

@Component
class AmdLinuxGpuUsageProvider(private val sensorFileReader: SensorFileReader) : GpuUsageProvider {

    override val name = "AMD (amdgpu)"

    private val defaultDrmDirectory = Path("/sys/class/drm")
    private val cardName = Regex("""card\d+""")

    override fun isAvailable(): Boolean = isAvailable(defaultDrmDirectory)

    override fun findUsage(): List<GpuUsageResponse> = findUsage(defaultDrmDirectory)

    // only checks that the file exists, because reading it can fail while the gpu is suspended
    fun isAvailable(drmDirectory: Path): Boolean = cards(drmDirectory).any { usageFile(it).exists() }

    fun findUsage(drmDirectory: Path): List<GpuUsageResponse> = cards(drmDirectory).mapNotNull { card ->
        val device = card.resolve("device")
        sensorFileReader.readLong(usageFile(card))?.let { percent ->
            GpuUsageResponse(
                id = card.name,
                percent = percent.toInt(),
                videoEnginePercent = sensorFileReader.readLong(device.resolve("vcn_busy_percent"))?.toInt(),
                memoryUsedBytes = sensorFileReader.readLong(device.resolve("mem_info_vram_used")),
                memoryTotalBytes = sensorFileReader.readLong(device.resolve("mem_info_vram_total")),
                temperatureCelsius = sensorFileReader.entries(device.resolve("hwmon"))
                    .firstNotNullOfOrNull(sensorFileReader::readTemperature),
            )
        }
    }

    private fun usageFile(card: Path): Path = card.resolve("device/gpu_busy_percent")

    // connectors like card1-DP-1 are in the same directory
    private fun cards(drmDirectory: Path): List<Path> = sensorFileReader.entries(drmDirectory)
        .filter { cardName.matches(it.name) }
        .sortedBy { it.name }
}
