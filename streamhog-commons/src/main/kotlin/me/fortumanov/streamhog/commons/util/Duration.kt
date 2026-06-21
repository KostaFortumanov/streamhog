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