package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

@Entity
@Table(name = "scheduled_tasks")
data class ScheduledTaskState(
    @Id
    @Column(name = "task_key")
    val key: String,

    @Column(name = "enabled")
    val enabled: Boolean,

    @Column(name = "occurrence")
    @Enumerated(EnumType.STRING)
    val occurrence: TaskOccurrence,

    @Column(name = "interval_minutes")
    val intervalMinutes: Int? = null,

    @Column(name = "time_of_day")
    val timeOfDay: LocalTime? = null,

    @Column(name = "day_of_week")
    @Enumerated(EnumType.STRING)
    val dayOfWeek: DayOfWeek? = null,

    @Column(name = "last_started")
    val lastStarted: LocalDateTime? = null,

    @Column(name = "last_finished")
    val lastFinished: LocalDateTime? = null,

    @Column(name = "last_result")
    @Enumerated(EnumType.STRING)
    val lastResult: TaskResult? = null,

    @Column(name = "last_error")
    val lastError: String? = null,
)
