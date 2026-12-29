package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.DailyWatchTime
import me.fortumanov.streamhog.library.domain.StatisticsGrouping
import me.fortumanov.streamhog.library.domain.StatisticsPeriod
import me.fortumanov.streamhog.library.domain.api.LibraryStatisticsResponse
import me.fortumanov.streamhog.library.domain.api.TitleWatchTimeResponse
import me.fortumanov.streamhog.library.domain.api.WatchStatisticsResponse
import me.fortumanov.streamhog.library.domain.api.WatchTimeBucketResponse
import me.fortumanov.streamhog.library.domain.api.WatchTimeBucketTitleResponse
import me.fortumanov.streamhog.library.repository.EpisodeRepository
import me.fortumanov.streamhog.library.repository.MediaItemRepository
import me.fortumanov.streamhog.library.repository.MovieRepository
import me.fortumanov.streamhog.library.repository.PersonRepository
import me.fortumanov.streamhog.library.repository.SeasonRepository
import me.fortumanov.streamhog.library.repository.TvShowRepository
import me.fortumanov.streamhog.library.repository.WatchTimeRepository
import org.springframework.stereotype.Service
import java.time.LocalDate

@Service
class StatisticsService(
    private val movieRepository: MovieRepository,
    private val tvShowRepository: TvShowRepository,
    private val seasonRepository: SeasonRepository,
    private val episodeRepository: EpisodeRepository,
    private val personRepository: PersonRepository,
    private val mediaItemRepository: MediaItemRepository,
    private val watchTimeRepository: WatchTimeRepository,
) {

    fun findLibraryStatistics() = LibraryStatisticsResponse(
        movies = movieRepository.count(),
        tvShows = tvShowRepository.count(),
        seasons = seasonRepository.count(),
        episodes = episodeRepository.count(),
        people = personRepository.countCredited(),
        durationMillis = mediaItemRepository.sumDurationMillis(),
    )

    fun findWatchStatistics(
        period: StatisticsPeriod,
        grouping: StatisticsGrouping,
        userId: Long?,
        today: LocalDate = LocalDate.now(),
    ): WatchStatisticsResponse {
        val since = period.firstDay(today)
        val daily = watchTimeRepository.findDaily(since, userId)

        return WatchStatisticsResponse(
            watchedMillis = daily.sumOf { it.watchedMillis },
            timeline = timeline(
                daily = daily,
                start = if (period == StatisticsPeriod.ALL) daily.firstOrNull()?.day ?: today else since,
                today = today,
                grouping = grouping,
            ),
            titles = titles(daily),
            users = watchTimeRepository.findByUser(since, userId),
        )
    }

    private fun timeline(
        daily: List<DailyWatchTime>,
        start: LocalDate,
        today: LocalDate,
        grouping: StatisticsGrouping,
    ): List<WatchTimeBucketResponse> {
        val watched = daily.groupBy { grouping.startOf(it.day) }
        return generateSequence(grouping.startOf(start), grouping::next)
            .takeWhile { it <= today }
            .map { toBucketResponse(it, watched[it].orEmpty()) }
            .toList()
    }

    private fun toBucketResponse(start: LocalDate, watched: List<DailyWatchTime>) = WatchTimeBucketResponse(
        start = start,
        watchedMillis = watched.sumOf { it.watchedMillis },
        titles = watched.groupBy { it.titleId }
            .map { [titleId, items] -> WatchTimeBucketTitleResponse(titleId, items.sumOf { it.watchedMillis }) }
            .sortedByDescending { it.watchedMillis },
    )

    private fun titles(daily: List<DailyWatchTime>): List<TitleWatchTimeResponse> =
        daily.groupBy { it.titleId }
            .map { [titleId, items] ->
                val item = items.first()
                TitleWatchTimeResponse(
                    id = titleId,
                    title = item.title ?: "Unknown title",
                    mediaItemId = item.mediaItemId.takeIf { item.tvShowId == null },
                    tvShowId = item.tvShowId,
                    watchedMillis = items.sumOf { it.watchedMillis },
                )
            }
            .sortedWith(compareByDescending<TitleWatchTimeResponse> { it.watchedMillis }.thenBy { it.title })
}
