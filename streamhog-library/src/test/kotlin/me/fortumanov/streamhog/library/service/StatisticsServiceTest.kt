package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.DailyWatchTime
import me.fortumanov.streamhog.library.domain.StatisticsGrouping
import me.fortumanov.streamhog.library.domain.StatisticsPeriod
import me.fortumanov.streamhog.library.repository.EpisodeRepository
import me.fortumanov.streamhog.library.repository.MediaItemRepository
import me.fortumanov.streamhog.library.repository.MovieRepository
import me.fortumanov.streamhog.library.repository.PersonRepository
import me.fortumanov.streamhog.library.repository.SeasonRepository
import me.fortumanov.streamhog.library.repository.TvShowRepository
import me.fortumanov.streamhog.library.repository.WatchTimeRepository
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import java.time.LocalDate

class StatisticsServiceTest : FunSpec({

    val today = LocalDate.of(2026, 12, 25)

    fun movie(day: LocalDate, watchedMillis: Long) =
        DailyWatchTime(day, mediaItemId = 1, tvShowId = null, title = "Movie", watchedMillis)

    fun episode(day: LocalDate, mediaItemId: Long, watchedMillis: Long) =
        DailyWatchTime(day, mediaItemId, tvShowId = 9, title = "Show", watchedMillis)

    lateinit var repository: WatchTimeRepository
    lateinit var service: StatisticsService

    beforeEach {
        repository = mock(WatchTimeRepository::class.java)
        service = StatisticsService(
            mock(MovieRepository::class.java),
            mock(TvShowRepository::class.java),
            mock(SeasonRepository::class.java),
            mock(EpisodeRepository::class.java),
            mock(PersonRepository::class.java),
            mock(MediaItemRepository::class.java),
            repository,
        )
    }

    test("should have every day of a week, also without watch time") {
        `when`(repository.findDaily(LocalDate.of(2026, 12, 19), 1)).thenReturn(
            listOf(movie(LocalDate.of(2026, 12, 20), 5), movie(today, 7)),
        )

        val statistics = service.findWatchStatistics(StatisticsPeriod.WEEK, StatisticsGrouping.DAY, userId = 1, today)
        statistics.watchedMillis shouldBe 12
        statistics.timeline.map { it.start.dayOfMonth to it.watchedMillis } shouldContainExactly
            listOf(19 to 0L, 20 to 5L, 21 to 0L, 22 to 0L, 23 to 0L, 24 to 0L, 25 to 7L)
    }

    test("should sum months from the first one with watch time") {
        `when`(repository.findDaily(LocalDate.EPOCH, null)).thenReturn(
            listOf(
                movie(LocalDate.of(2026, 10, 30), 1),
                movie(LocalDate.of(2026, 10, 31), 2),
                movie(LocalDate.of(2026, 12, 1), 4),
            ),
        )

        val statistics = service.findWatchStatistics(StatisticsPeriod.ALL, StatisticsGrouping.MONTH, userId = null, today)
        statistics.timeline.map { it.start to it.watchedMillis } shouldContainExactly listOf(
            LocalDate.of(2026, 10, 1) to 3L,
            LocalDate.of(2026, 11, 1) to 0L,
            LocalDate.of(2026, 12, 1) to 4L,
        )
    }

    test("should sum weeks from monday to sunday") {
        `when`(repository.findDaily(LocalDate.of(2026, 11, 26), null)).thenReturn(
            listOf(
                movie(LocalDate.of(2026, 12, 13), 1),
                movie(LocalDate.of(2026, 12, 14), 2),
                movie(LocalDate.of(2026, 12, 20), 4),
                movie(today, 8),
            ),
        )

        val statistics = service.findWatchStatistics(StatisticsPeriod.MONTH, StatisticsGrouping.WEEK, userId = null, today)
        statistics.timeline.map { it.start to it.watchedMillis } shouldContainExactly listOf(
            LocalDate.of(2026, 11, 23) to 0L,
            LocalDate.of(2026, 11, 30) to 0L,
            LocalDate.of(2026, 12, 7) to 1L,
            LocalDate.of(2026, 12, 14) to 6L,
            LocalDate.of(2026, 12, 21) to 8L,
        )
    }

    test("should sum episodes per tv show") {
        `when`(repository.findDaily(LocalDate.of(2026, 12, 19), null)).thenReturn(
            listOf(
                movie(today.minusDays(1), 6),
                episode(today, mediaItemId = 2, 3),
                episode(today, mediaItemId = 3, 4),
                movie(today, 2),
            ),
        )

        val statistics = service.findWatchStatistics(StatisticsPeriod.WEEK, StatisticsGrouping.DAY, userId = null, today)
        statistics.titles.map { Triple(it.title, it.mediaItemId ?: it.tvShowId, it.watchedMillis) } shouldContainExactly
            listOf(Triple("Movie", 1L, 8L), Triple("Show", 9L, 7L))
        statistics.timeline.last().titles.map { it.titleId to it.watchedMillis } shouldContainExactly
            listOf("tv-show-9" to 7L, "media-1" to 2L)
    }
})
