package me.fortumanov.streamhog.library.domain

import org.springframework.scheduling.support.CronExpression
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class TaskSchedule(
    val occurrence: TaskOccurrence,
    val intervalMinutes: Int? = null,
    val timeOfDay: LocalTime? = null,
    val dayOfWeek: DayOfWeek? = null,
) {

    init {
        when (occurrence) {
            TaskOccurrence.INTERVAL -> require(intervalMinutes != null && intervalMinutes in 1..MAX_INTERVAL_MINUTES) {
                "Interval must be between 1 minute and 7 days"
            }

            TaskOccurrence.DAILY -> require(timeOfDay != null) { "Time of day is required for daily tasks" }
            TaskOccurrence.WEEKLY -> require(timeOfDay != null && dayOfWeek != null) {
                "Time of day and day of week are required for weekly tasks"
            }
        }
    }

    fun next(after: LocalDateTime, anchor: LocalDateTime): LocalDateTime = when (occurrence) {
        TaskOccurrence.INTERVAL -> {
            val interval = Duration.ofMinutes(requireNotNull(intervalMinutes).toLong())
            val steps = Math.floorDiv(Duration.between(anchor, after).seconds, interval.seconds) + 1
            anchor.plus(interval.multipliedBy(maxOf(steps, 1)))
        }

        TaskOccurrence.DAILY -> nextAt(after, "*")
        TaskOccurrence.WEEKLY -> nextAt(after, requireNotNull(dayOfWeek).name.take(3))
    }

    private fun nextAt(after: LocalDateTime, dayOfWeek: String): LocalDateTime {
        val time = requireNotNull(timeOfDay)
        return requireNotNull(CronExpression.parse("0 ${time.minute} ${time.hour} * * $dayOfWeek").next(after))
    }

    companion object {

        const val MAX_INTERVAL_MINUTES = 7 * 24 * 60

        fun of(
            occurrence: TaskOccurrence,
            intervalMinutes: Int?,
            timeOfDay: LocalTime?,
            dayOfWeek: DayOfWeek?,
        ) = TaskSchedule(
            occurrence = occurrence,
            intervalMinutes = intervalMinutes.takeIf { occurrence == TaskOccurrence.INTERVAL },
            timeOfDay = timeOfDay?.truncatedTo(ChronoUnit.MINUTES).takeIf { occurrence != TaskOccurrence.INTERVAL },
            dayOfWeek = dayOfWeek.takeIf { occurrence == TaskOccurrence.WEEKLY },
        )
    }
}
