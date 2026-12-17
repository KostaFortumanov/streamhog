package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.*
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.nio.file.Path

@Service
class LibraryRefreshService(
    private val libraryScannerService: LibraryScannerService,
    private val metadataRefreshService: MetadataRefreshService,
    private val tvShowService: TvShowService,
    private val movieService: MovieService,
    private val mediaItemService: MediaItemService,
) {

    private val logger = loggerFor<LibraryRefreshService>()

    @Async
    fun refreshLibrary(library: Library, options: RefreshOptions) {
        libraryScannerService.scanLibrary(library, forceImageUpdate = options.replaceImages)
        when (library.type) {
            LibraryType.MOVIES -> movieService.findMoviesByLibraryId(library.id).forEach { movie ->
                safely("movie", movie.id) { metadataRefreshService.refreshMovie(movie, options) }
            }

            LibraryType.TV_SHOWS -> tvShowService.findTvShowsByLibraryId(library.id).forEach {
                refreshTvShowMetadata(it, options)
            }
        }
    }

    @Async
    fun refreshTvShow(tvShow: TvShow, options: RefreshOptions) {
        tvShowService.findLibrariesByTvShowId(tvShow.id).forEach { library ->
            safely("tv show folder", tvShow.id) {
                libraryScannerService.scanTvShowFolder(library, Path.of(tvShow.path))
            }
        }
        refreshTvShowMetadata(tvShow, options)
    }

    @Async
    fun refreshSeason(season: Season, options: RefreshOptions) {
        tvShowService.findLibrariesByTvShowId(season.tvShow.id).forEach { library ->
            safely("season folder", season.id) {
                libraryScannerService.scanTvShowFolder(library, Path.of(season.tvShow.path), season.number)
            }
        }
        refreshSeasonMetadata(season, options)
    }

    @Async
    fun refreshMediaItem(mediaItem: MediaItem, options: RefreshOptions) {
        mediaItemService.findLibrariesByMediaItemId(mediaItem.id).forEach { library ->
            safely("media item file", mediaItem.id) {
                libraryScannerService.rescanMediaItemFile(library, Path.of(mediaItem.path))
            }
        }

        val movie = movieService.findMovieByMediaItemId(mediaItem.id)
        if (movie != null) {
            safely("movie", movie.id) { metadataRefreshService.refreshMovie(movie, options) }
        } else {
            tvShowService.findEpisodeByMediaItemId(mediaItem.id)?.let { episode ->
                safely("episode", episode.id) { metadataRefreshService.refreshEpisode(episode, options) }
            }
        }
    }

    @Async
    fun replaceMovieMetadata(movie: Movie) {
        safely("movie", movie.id) { metadataRefreshService.refreshMovie(movie, REPLACE_ALL) }
    }

    @Async
    fun replaceTvShowMetadata(tvShow: TvShow) {
        refreshTvShowMetadata(tvShow, REPLACE_ALL)
    }

    private fun refreshTvShowMetadata(tvShow: TvShow, options: RefreshOptions) {
        safely("tv show", tvShow.id) { metadataRefreshService.refreshTvShow(tvShow, options) }
        tvShowService.findSeasonsByTvShowId(tvShow.id).forEach { refreshSeasonMetadata(it, options) }
    }

    private fun refreshSeasonMetadata(season: Season, options: RefreshOptions) {
        safely("season", season.id) { metadataRefreshService.refreshSeason(season, options) }
        tvShowService.findEpisodesBySeasonId(season.id).forEach { episode ->
            safely("episode", episode.id) { metadataRefreshService.refreshEpisode(episode, options) }
        }
    }

    private fun safely(item: String, id: Long, block: () -> Unit) = runCatching(block).onFailure {
        logger.error("Refreshing [{}] with id [{}] failed with error [{}]", item, id, it.message, it)
    }

    companion object {

        private val REPLACE_ALL = RefreshOptions(replaceMetadata = true, replaceImages = true)
    }
}
