package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.TaskOccurrence
import me.fortumanov.streamhog.library.domain.TaskResult
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

data class ScheduledTaskResponse(
    val key: String,
    val name: String,
    val description: String,
    val enabled: Boolean,
    val occurrence: TaskOccurrence,
    val intervalMinutes: Int?,
    val timeOfDay: LocalTime?,
    val dayOfWeek: DayOfWeek?,
    val running: Boolean,
    val progressCurrent: Int?,
    val progressTotal: Int?,
    val lastStarted: LocalDateTime?,
    val lastFinished: LocalDateTime?,
    val lastResult: TaskResult?,
    val lastError: String?,
    val nextRun: LocalDateTime?,
)
