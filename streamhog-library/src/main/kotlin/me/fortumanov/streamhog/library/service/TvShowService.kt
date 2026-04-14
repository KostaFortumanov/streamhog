package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.repository.EpisodeRepository
import me.fortumanov.streamhog.library.repository.SeasonRepository
import me.fortumanov.streamhog.library.repository.TvShowRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.nio.file.Path
import kotlin.io.path.absolutePathString

@Service
class TvShowService(
    private val repository: TvShowRepository,
    private val seasonRepository: SeasonRepository,
    private val episodeRepository: EpisodeRepository,
) {

    fun findTvShowById(id: Long): TvShow? = repository.findByIdOrNull(id)

    fun findSeasonById(id: Long): Season? = seasonRepository.findByIdOrNull(id)

    fun findEpisodeById(id: Long): Episode? = episodeRepository.findByIdOrNull(id)

    fun findTvShowByPath(path: Path): TvShow? = repository.findByPath(path.absolutePathString())

    fun saveTvShow(tvShow: TvShow): TvShow = repository.save(tvShow)

    fun updateTvShowImages(tvShow: TvShow, images: List<Image>) {
        val imagesByType = images.associateBy { it.type }
        repository.updateImages(
            id = tvShow.id,
            poster = imagesByType[ImageType.POSTER],
            backdrop = imagesByType[ImageType.BACKDROP],
            thumbnail = imagesByType[ImageType.THUMBNAIL],
            logo = imagesByType[ImageType.LOGO],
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

    fun saveEpisode(episode: Episode): Episode = episodeRepository.save(episode)
}
