package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.service.UserHomeConfiguration
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.api.MediaCardItemResponse
import me.fortumanov.streamhog.library.domain.api.SeasonDetailsResponse
import me.fortumanov.streamhog.library.domain.api.SeasonResponse
import me.fortumanov.streamhog.library.domain.api.TvShowDetailsResponse
import me.fortumanov.streamhog.library.repository.*
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.nio.file.Path
import kotlin.io.path.absolutePathString

@Service
class TvShowService(
    private val repository: TvShowRepository,
    private val seasonRepository: SeasonRepository,
    private val episodeRepository: EpisodeRepository,
    private val tvShowGenreRepository: TvShowGenreRepository,
    private val tvShowExternalRatingRepository: TvShowExternalRatingRepository,
    private val episodePersonRepository: EpisodePersonRepository,
    private val episodeExternalRatingRepository: EpisodeExternalRatingRepository,
    private val tvShowPersonRepository: TvShowPersonRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val imageUrlService: ImageUrlService,
    private val mapper: Mapper,
    private val homeConfiguration: UserHomeConfiguration,
) {

    fun findTvShowById(id: Long): TvShow? = repository.findByIdOrNull(id)

    fun findTvShowDetails(tvShow: TvShow, userId: Long): TvShowDetailsResponse {
        val nextUpItem = watchHistoryRepository.findNextUpForShow(userId, tvShow.id)
            ?: episodeRepository.findFirstInShow(tvShow.id, userId).takeIf { it?.watched == false }
        val preferEpisodeThumbnail = homeConfiguration.preferEpisodeThumbnail(userId)
        val nextUp = nextUpItem?.let { mapper.toMediaCardItemResponse(it, preferEpisodeThumbnail) }
        val cast = tvShowPersonRepository.findByTvShowIdOrderBySort(tvShow.id)
            .map { mapper.toCastResponse(it.person, it.role) }
        val seasons = findTvShowSeasons(tvShow, userId)

        return TvShowDetailsResponse(
            id = tvShow.id,
            title = tvShow.title,
            overview = tvShow.overview,
            year = tvShow.releaseDate?.year?.toString(),
            runtime = tvShow.runtime,
            status = tvShow.status,
            parentalRating = tvShow.parentalRating?.label,
            genres = findGenreNamesByTvShowId(tvShow.id),
            backdropUrl = tvShow.backdrop?.id?.let { imageUrlService.tvShowImageUrl(tvShow.id, it) },
            logoUrl = tvShow.logo?.id?.let { imageUrlService.tvShowImageUrl(tvShow.id, it) },
            ratings = mapper.toRatingResponse(findExternalRatingsByTvShowId(tvShow.id)),
            nextUp = nextUp,
            remaining = nextUpItem?.let(mapper::remaining),
            watched = seasons.isNotEmpty() && seasons.all { it.unwatchedEpisodeCount == 0 },
            seasons = seasons,
            cast = cast,
        )
    }

    fun findTvShowSeasons(tvShow: TvShow, userId: Long): List<SeasonResponse> {
        val unwatchedBySeason = episodeRepository.countUnwatchedBySeason(tvShow.id, userId)
            .associate { it.seasonId to it.unwatchedCount.toInt() }
        return seasonRepository.findByTvShowId(tvShow.id).map {
            SeasonResponse(
                id = it.id,
                label = it.label,
                number = it.number,
                overview = it.overview,
                imageUrl = imageUrlService.seasonImageUrl(it.id, it.image)
                    ?: tvShow.poster?.id?.let { posterId ->
                        imageUrlService.tvShowImageUrl(tvShow.id, posterId)
                    },
                unwatchedEpisodeCount = unwatchedBySeason[it.id] ?: 0,
            )
        }
    }

    fun findSeasonById(id: Long): Season? = seasonRepository.findByIdOrNull(id)

    fun findSeasonDetails(tvShow: TvShow, seasonNumber: Int, userId: Long): SeasonDetailsResponse? =
        seasonRepository.findByTvShowIdAndNumber(tvShow.id, seasonNumber)?.let { season ->
            val episodes = episodeRepository.findAllInSeason(season.id, userId)
                .map(mapper::toMediaCardItemResponse)
            SeasonDetailsResponse(
                id = season.id,
                number = season.number,
                label = season.label,
                overview = season.overview,
                year = season.releaseDate?.year?.toString(),
                episodeCount = episodes.size,
                tvShowId = tvShow.id,
                tvShowTitle = tvShow.title,
                episodes = episodes,
            )
        }

    fun findPersonEpisodes(tvShow: TvShow, personId: Long, userId: Long): List<MediaCardItemResponse> =
        episodeRepository.findAllForPersonInTvShow(personId, tvShow.id, userId)
            .map(mapper::toMediaCardItemResponse)

    fun findEpisodeById(id: Long): Episode? = episodeRepository.findByIdOrNull(id)

    fun findEpisodeByMediaItemId(mediaItem: Long): Episode? = episodeRepository.findByMediaItemId(mediaItem)

    fun findInSeasonAfterEpisode(seasonId: Long, episodeNumber: Int, userId: Long): List<MediaItemWithWatchHistory> =
        episodeRepository.findInSeasonAfterEpisode(seasonId, episodeNumber, userId)

    fun findTvShowByPath(path: Path): TvShow? = repository.findByPath(path.absolutePathString())

    fun saveTvShow(tvShow: TvShow): TvShow = repository.save(tvShow)

    fun updateTvShowStatus(tvShow: TvShow, status: TvShowStatus?) {
        repository.updateStatus(tvShow.id, status)
    }

    fun updateTvShowImages(tvShow: TvShow, images: List<Image>) {
        val imagesByType = images.associateBy { it.type }
        repository.updateImages(
            id = tvShow.id,
            poster = imagesByType[ImageType.POSTER] ?: tvShow.poster,
            backdrop = imagesByType[ImageType.BACKDROP] ?: tvShow.backdrop,
            thumbnail = imagesByType[ImageType.THUMBNAIL] ?: tvShow.thumbnail,
            logo = imagesByType[ImageType.LOGO] ?: tvShow.logo,
        )
    }

    fun updateSeasonImage(season: Season, image: Image?) {
        seasonRepository.updateImage(season.id, image)
    }

    fun updateEpisodeImage(episode: Episode, image: Image?) {
        episodeRepository.updateImage(episode.id, image)
    }

    fun findTvShowSeasons(tvShow: TvShow, seasonNumbers: List<Int>): List<Season> =
        seasonRepository.findByTvShowIdAndNumberIn(tvShow.id, seasonNumbers)

    fun saveSeason(season: Season): Season = seasonRepository.save(season)

    fun findSeasonsByTvShowId(tvShowId: Long): List<Season> = seasonRepository.findByTvShowId(tvShowId)

    fun findEpisodesBySeasonId(seasonId: Long): List<Episode> = episodeRepository.findBySeasonId(seasonId)

    fun findMediaItemIdsBySeasonId(seasonId: Long): List<Long> = episodeRepository.findMediaItemIdsBySeasonId(seasonId)

    fun findMediaItemIdsByTvShowId(tvShowId: Long): List<Long> = episodeRepository.findMediaItemIdsByTvShowId(tvShowId)

    fun findLibrariesByTvShowId(tvShowId: Long): List<Library> = episodeRepository.findLibrariesByTvShowId(tvShowId)

    fun findTvShowsByLibraryId(libraryId: Long): List<TvShow> = episodeRepository.findTvShowsByLibraryId(libraryId)

    fun saveEpisode(episode: Episode): Episode = episodeRepository.save(episode)

    fun findGenreNamesByTvShowId(tvShowId: Long): List<String> =
        tvShowGenreRepository.findGenreNamesByTvShowId(tvShowId)

    fun findExternalRatingsByTvShowId(tvShowId: Long): List<TvShowExternalRating> =
        tvShowExternalRatingRepository.findByTvShowId(tvShowId)

    fun findExternalRatingsByEpisodeId(episodeId: Long): List<EpisodeExternalRating> =
        episodeExternalRatingRepository.findByEpisodeId(episodeId)

    fun findEpisodePeopleByEpisodeId(episodeId: Long): List<EpisodePerson> =
        episodePersonRepository.findByEpisodeId(episodeId)
}
