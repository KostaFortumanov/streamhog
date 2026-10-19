package me.fortumanov.streamhog.library.domain

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

class TaskScheduleTest : FunSpec({

    val now = LocalDateTime.of(2026, 10, 5, 14, 22, 30) // monday

    fun interval(minutes: Int) = TaskSchedule(TaskOccurrence.INTERVAL, intervalMinutes = minutes)

    test("interval counts from the anchor") {
        val anchor = LocalDateTime.of(2026, 10, 5, 13, 0)
        interval(60).next(now, anchor) shouldBe LocalDateTime.of(2026, 10, 5, 15, 0)
        interval(120).next(now, anchor) shouldBe LocalDateTime.of(2026, 10, 5, 15, 0)
        interval(180).next(now, anchor) shouldBe LocalDateTime.of(2026, 10, 5, 16, 0)
        interval(5).next(now, anchor) shouldBe LocalDateTime.of(2026, 10, 5, 14, 25)
    }

    test("interval runs one step after a recent anchor") {
        val anchor = LocalDateTime.of(2026, 10, 5, 14, 20)
        interval(120).next(now, anchor) shouldBe LocalDateTime.of(2026, 10, 5, 16, 20)
    }

    test("interval on an exact step runs at the following one") {
        val anchor = LocalDateTime.of(2026, 10, 5, 14, 0)
        interval(5).next(LocalDateTime.of(2026, 10, 5, 14, 25), anchor) shouldBe LocalDateTime.of(2026, 10, 5, 14, 30)
    }

    test("daily runs at the time of day") {
        TaskSchedule(TaskOccurrence.DAILY, timeOfDay = LocalTime.of(3, 30)).next(now, now) shouldBe
                LocalDateTime.of(2026, 10, 6, 3, 30)
    }

    test("weekly runs on the day of week at the time of day") {
        TaskSchedule(TaskOccurrence.WEEKLY, timeOfDay = LocalTime.of(3, 30), dayOfWeek = DayOfWeek.SATURDAY)
            .next(now, now) shouldBe LocalDateTime.of(2026, 10, 10, 3, 30)
    }

    test("rejects missing or out of range fields") {
        shouldThrow<IllegalArgumentException> { interval(0) }
        shouldThrow<IllegalArgumentException> { interval(TaskSchedule.MAX_INTERVAL_MINUTES + 1) }
        shouldThrow<IllegalArgumentException> { TaskSchedule(TaskOccurrence.DAILY) }
        shouldThrow<IllegalArgumentException> { TaskSchedule(TaskOccurrence.WEEKLY, timeOfDay = LocalTime.NOON) }
    }

    test("of drops the fields the occurrence doesn't use") {
        TaskSchedule.of(TaskOccurrence.INTERVAL, 30, LocalTime.NOON, DayOfWeek.MONDAY) shouldBe interval(30)
        TaskSchedule.of(TaskOccurrence.DAILY, 30, LocalTime.of(3, 30, 15), DayOfWeek.MONDAY) shouldBe
                TaskSchedule(TaskOccurrence.DAILY, timeOfDay = LocalTime.of(3, 30))
    }
})
