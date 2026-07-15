package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.alsoIfFalse
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.FileExtensions
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.LibraryType
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

@Service
class LibraryScannerService(
    private val libraryService: LibraryService,
    private val movieScanService: MovieScanService,
    private val tvShowScanService: TvShowScanService,
    private val subtitleService: SubtitleService,
) {

    val logger = loggerFor<LibraryScannerService>()

    fun scanAllLibraries() {
        libraryService.findAllLibraries().forEach(::scanLibrary)
    }

    fun scanLibrary(library: Library) {
        directoryPaths(library).forEach { path ->
            // TODO handle exceptions if one fails. Parallel scan?
            val files = Files.walk(path, fileWalkDepth(library)).use { stream ->
                stream.filter { it.isRegularFile() }.toList()
            }
            val videoFiles = files.filter { it.extension in FileExtensions.VIDEO_EXTENSIONS }
            val subtitlesFiles = files.filter { it.extension in FileExtensions.SUBTITLE_EXTENSIONS }
            val subtitlesPerVideo = subtitleService.matchSubtitles(videoFiles, subtitlesFiles)

            when (library.type) {
                LibraryType.MOVIES -> videoFiles.forEach {
                    movieScanService.scanMovie(
                        moviePath = it,
                        subtitlePaths = subtitlesPerVideo[it].orEmpty(),
                        library = library,
                    )
                }

                LibraryType.TV_SHOWS -> groupByTvShowFolder(
                    libraryPath = path,
                    episodePaths = videoFiles,
                ).forEach { [tvShowPath, episodePaths] ->
                    scanTvShow(
                        tvShowPath = tvShowPath,
                        episodePaths = episodePaths,
                        subtitlesPerVideo = subtitlesPerVideo,
                        library = library,
                    )
                }
            }
        }

        libraryService.updateThumbnailAndDateRefreshed(library)
    }

    private fun scanTvShow(
        tvShowPath: Path,
        episodePaths: List<Path>,
        subtitlesPerVideo: Map<Path, List<Path>>,
        library: Library,
    ) {
        val tvShow = tvShowScanService.scanTvShow(tvShowPath, library)

        val episodePathsAndNumbering = tvShowScanService.parseEpisodesNumbering(tvShowPath, episodePaths)
        val seasonMap = tvShowScanService.scanSeasons(tvShow, episodePathsAndNumbering.values.toList())

        episodePathsAndNumbering.forEach { episodePath, (season, episode) ->
            tvShowScanService.scanEpisode(
                tvShow = tvShow,
                episodePath = episodePath,
                subtitlePaths = subtitlesPerVideo[episodePath].orEmpty(),
                season = seasonMap.getValue(season),
                episodeNumber = episode,
                library = library,
            )
        }
    }

    private fun directoryPaths(library: Library) = library.paths
        .map { Path.of(it) }
        .filter {
            Files.isDirectory(it).alsoIfFalse {
                logger.warn("Library [{}] path [{}] is not a directory", library.title, it)
            }
        }

    private fun groupByTvShowFolder(libraryPath: Path, episodePaths: List<Path>): Map<Path, List<Path>> =
        episodePaths.mapNotNull { episodePath ->
            val showFolder = libraryPath.relativize(episodePath).getName(0)
            libraryPath.resolve(showFolder).takeIf { it.isDirectory() }?.let { it to episodePath }
        }.groupBy({ it.first }, { it.second })

    private fun fileWalkDepth(library: Library) = when (library.type) {
        LibraryType.MOVIES -> 2
        LibraryType.TV_SHOWS -> 3
    }
}
