package me.fortumanov.streamhog.library.transcode

import me.fortumanov.streamhog.library.domain.playback.TranscodeProgress

class ProgressParser {

    private val values = mutableMapOf<String, String>()

    fun parse(line: String): TranscodeProgress? {
        val separator = line.indexOf('=')
        if (separator <= 0) {
            return null
        }
        val key = line.substring(0, separator).trim()
        val value = line.substring(separator + 1).trim()
        values[key] = value

        return if (key == "progress") {
            TranscodeProgress(
                frame = values["frame"]?.toLongOrNull(),
                fps = values["fps"]?.toDoubleOrNull(),
                outTimeMillis = values["out_time_us"]?.toLongOrNull()?.let { it / 1000 },
                speed = values["speed"]?.removeSuffix("x")?.toDoubleOrNull(),
                finished = value == "end",
            ).also { values.clear() }
        } else {
            null
        }
    }
}
