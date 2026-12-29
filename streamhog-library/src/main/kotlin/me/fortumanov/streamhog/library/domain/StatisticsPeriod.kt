package me.fortumanov.streamhog.library.domain

import java.time.LocalDate

enum class StatisticsPeriod {
    WEEK,
    MONTH,
    QUARTER,
    YEAR,
    ALL;

    fun firstDay(today: LocalDate): LocalDate = when (this) {
        WEEK -> today.minusDays(6)
        MONTH -> today.minusDays(29)
        QUARTER -> today.minusDays(89)
        YEAR -> today.withDayOfMonth(1).minusMonths(11)
        ALL -> LocalDate.EPOCH
    }
}
