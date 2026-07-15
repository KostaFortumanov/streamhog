package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.event.EpisodeSavedEvent
import me.fortumanov.streamhog.library.event.SeasonSavedEvent
import me.fortumanov.streamhog.library.event.TvShowSavedEvent
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.name

@Service
class TvShowScanService(
    private val tvShowService: TvShowService,
    private val tvShowMetadataService: TvShowMetadataService,
    private val videoMetadataProviders: List<VideoMetadataProvider>,
    private val nameParser: NameParser,
    private val mediaItemService: MediaItemService,
    private val eventPublisher: ApplicationEventPublisher,
) {

    @Transactional
    fun scanTvShow(tvShowPath: Path, library: Library): TvShow = tvShowService.findTvShowByPath(tvShowPath) ?: run {
        val (title, year) = nameParser.parseNameAndYear(tvShowPath, library.paths)

        val externalTvShow = videoMetadataProviders.firstNotNullOfOrNull { provider ->
            provider.identifyTvShow(title = title, year = year, externalIds = emptyMap())
        }

        val tvShowTitle = externalTvShow?.title ?: title
        tvShowService.saveTvShow(
            TvShow(
                id = 0L,
                title = tvShowTitle,
                sortTitle = nameParser.cleanSortName(tvShowTitle),
                originalTitle = externalTvShow?.originalTitle,
                overview = externalTvShow?.overview,
                parentalRating = externalTvShow?.parentalRating,
                releaseDate = externalTvShow?.releaseDate,
                runtime = externalTvShow?.runtime,
                language = externalTvShow?.language,
                path = tvShowPath.absolutePathString(),
                externalIds = externalTvShow?.externalIds ?: emptyMap()
            )
        ).also {
            eventPublisher.publishEvent(TvShowSavedEvent(it, externalTvShow?.images))
            tvShowMetadataService.importTvShowRelatedItems(
                tvShow = it,
                externalGenres = externalTvShow?.genres ?: emptyList(),
                externalKeywords = externalTvShow?.keywords ?: emptyList(),
                externalPeople = externalTvShow?.people ?: emptyList(),
                externalRatings = externalTvShow?.ratings ?: emptyList(),
            )
        }
    }

    @Transactional
    fun scanSeasons(tvShow: TvShow, episodeNumberings: List<ParsedEpisodeNumbering>): Map<Int, Season> {
        val seasonNumbers = episodeNumberings.map { it.season }.distinct()
        val existingSeasons = tvShowService.findTvShowSeasons(tvShow, seasonNumbers)
        val newSeasons = seasonNumbers
            .filter { seasonNumber -> existingSeasons.none { seasonNumber == it.number } }
            .map { scanSeason(tvShow, it) }

        return (existingSeasons + newSeasons).associateBy { it.number }
    }

    @Transactional
    fun scanEpisode(
        tvShow: TvShow,
        episodePath: Path,
        subtitlePaths: List<Path>,
        season: Season,
        episodeNumber: Int,
        library: Library,
    ) {
        val mediaItem = mediaItemService.scanAndSaveMediaItem(episodePath, subtitlePaths, library)
        if (mediaItem != null) {
            val externalEpisode = videoMetadataProviders.firstNotNullOfOrNull { provider ->
                provider.findTvEpisodeDetails(tvShow.externalIds, season.number, episodeNumber)
            }
            tvShowService.saveEpisode(
                Episode(
                    id = 0L,
                    title = externalEpisode?.title ?: episodePath.name,
                    number = episodeNumber,
                    overview = externalEpisode?.overview,
                    releaseDate = externalEpisode?.releaseDate,
                    mediaItem = mediaItem,
                    season = season,
                    externalIds = externalEpisode?.externalIds ?: emptyMap(),
                )
            ).also {
                eventPublisher.publishEvent(EpisodeSavedEvent(it, externalEpisode?.image))
                tvShowMetadataService.importEpisodeRelatedItems(
                    episode = it,
                    externalPeople = externalEpisode?.people ?: emptyList(),
                    externalRatings = externalEpisode?.ratings ?: emptyList(),
                )
            }
        }
    }

    fun parseEpisodesNumbering(tvShowPath: Path, episodePaths: List<Path>): Map<Path, ParsedEpisodeNumbering> =
        episodePaths.associateWith { nameParser.parseSeasonAndEpisode(tvShowPath, it) }

    private fun scanSeason(tvShow: TvShow, seasonNumber: Int): Season {
        val externalSeason = videoMetadataProviders.firstNotNullOfOrNull { provider ->
            provider.findTvSeasonDetails(tvShow.externalIds, seasonNumber)
        }
        return tvShowService.saveSeason(
            Season(
                id = 0L,
                title = externalSeason?.title ?: "Season $seasonNumber",
                number = seasonNumber,
                overview = externalSeason?.overview,
                releaseDate = externalSeason?.releaseDate,
                tvShow = tvShow,
            )
        ).also { eventPublisher.publishEvent(SeasonSavedEvent(it, externalSeason?.image)) }
    }
}
