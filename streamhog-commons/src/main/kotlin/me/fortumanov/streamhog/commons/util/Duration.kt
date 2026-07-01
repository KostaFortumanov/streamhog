package me.fortumanov.streamhog.commons.util

import kotlin.time.Duration

fun formatDuration(duration: Duration): String {
    val hours = duration.inWholeHours
    val minutes = duration.inWholeMinutes % 60
    val seconds = duration.inWholeSeconds

    return if (hours > 0) {
        "${hours}h ${minutes}m"
    } else if (minutes > 0) {
        "${minutes}m"
    } else {
        "${seconds}s"
    }
}

fun progress(durationMillis: Long, positionMillis: Long?, continueWatching: Boolean) =
    if (continueWatching && durationMillis > 0 && positionMillis != null && positionMillis > 0) {
        (positionMillis * 100 / durationMillis).toInt().coerceIn(0..100)
    } else 0