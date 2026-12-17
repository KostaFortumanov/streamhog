package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.event.EpisodeSavedEvent
import me.fortumanov.streamhog.library.event.SeasonSavedEvent
import me.fortumanov.streamhog.library.event.TvShowSavedEvent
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
    private val metadataProviders: MetadataProviders,
    private val nameParser: NameParser,
    private val mediaItemService: MediaItemService,
    private val eventPublisher: ApplicationEventPublisher,
) {

    val logger = loggerFor<TvShowScanService>()

    @Transactional
    fun scanTvShow(tvShowPath: Path, library: Library): TvShow = tvShowService.findTvShowByPath(tvShowPath) ?: run {
        val (title, year) = nameParser.parseNameAndYear(tvShowPath, library.paths)

        val externalTvShow = metadataProviders.ordered().firstNotNullOfOrNull { provider ->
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
                status = externalTvShow?.status,
                episodeOrders = externalTvShow?.episodeOrders ?: emptyList(),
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

    fun tvShowExists(tvShowPath: Path): Boolean = tvShowService.findTvShowByPath(tvShowPath) != null

    fun refreshTvShowStatus(tvShow: TvShow) {
        if (MetadataField.STATUS in tvShow.lockedFields) {
            return
        }

        runCatching {
            metadataProviders.ordered().firstNotNullOfOrNull { provider ->
                provider.identifyTvShow(tvShow.title, tvShow.releaseDate?.year?.toString(), tvShow.externalIds)
            }
        }.onSuccess { external ->
            if (external != null && external.status != tvShow.status) {
                logger.info("Updating tv show [{}] status to [{}]", tvShow.title, external.status)
                tvShowService.updateTvShowStatus(tvShow, external.status)
            }
        }.onFailure {
            logger.error("Refreshing tv show [{}] status failed with error [{}]", tvShow.title, it.message, it)
        }
    }

    @Transactional
    fun scanEpisode(
        tvShow: TvShow,
        episodePath: Path,
        subtitlePaths: List<Path>,
        season: Season,
        episodeNumber: Int,
        endEpisodeNumber: Int?,
        library: Library,
    ): Boolean {
        val mediaItem = mediaItemService.scanAndSaveMediaItem(episodePath, subtitlePaths, library)
        return if (mediaItem != null) {
            val externalEpisode = metadataProviders.findTvEpisodeDetails(
                externalIds = tvShow.externalIds,
                seasonNumber = season.number,
                episodeNumbers = episodeNumber..(endEpisodeNumber ?: episodeNumber),
                episodeOrder = tvShow.episodeOrder,
            )
            tvShowService.saveEpisode(
                Episode(
                    id = 0L,
                    title = externalEpisode?.title ?: episodePath.name,
                    number = episodeNumber,
                    endNumber = endEpisodeNumber,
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
            true
        } else {
            false
        }
    }

    fun parseEpisodesNumbering(tvShowPath: Path, episodePaths: List<Path>): Map<Path, ParsedEpisodeNumbering> =
        episodePaths.associateWith { nameParser.parseSeasonAndEpisode(tvShowPath, it) }

    private fun scanSeason(tvShow: TvShow, seasonNumber: Int): Season {
        val externalSeason = metadataProviders.ordered().firstNotNullOfOrNull { provider ->
            provider.findTvSeasonDetails(tvShow.externalIds, seasonNumber, tvShow.episodeOrder)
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
