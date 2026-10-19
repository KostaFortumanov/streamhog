package me.fortumanov.streamhog.library.service

import java.nio.file.Path
import kotlin.io.path.extension

fun containerFromExtension(path: Path): String? = when (path.extension.lowercase()) {
    "mkv" -> "matroska"
    "mp4", "m4v", "mov" -> "mp4"
    "webm" -> "webm"
    "avi" -> "avi"
    "ts", "m2ts" -> "mpegts"
    else -> null
}
