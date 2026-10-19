package me.fortumanov.streamhog.requests

import me.fortumanov.streamhog.library.domain.TaskOccurrence
import java.time.DayOfWeek
import java.time.LocalTime

data class ScheduledTaskUpdateRequest(
    val enabled: Boolean,
    val occurrence: TaskOccurrence,
    val intervalMinutes: Int?,
    val timeOfDay: LocalTime?,
    val dayOfWeek: DayOfWeek?,
)
