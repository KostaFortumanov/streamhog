package me.fortumanov.streamhog.library.service

import org.springframework.stereotype.Component
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readText

@Component
class SensorFileReader {

    fun read(file: Path): String? = runCatching { file.readText().trim() }.getOrNull()

    fun readLong(file: Path): Long? = read(file)?.toLongOrNull()

    fun readTemperature(sensor: Path): Int? =
        readLong(sensor.resolve("temp1_input"))?.let { (it / 1000).toInt() }

    fun entries(directory: Path): List<Path> =
        if (directory.isDirectory()) directory.listDirectoryEntries() else emptyList()
}
