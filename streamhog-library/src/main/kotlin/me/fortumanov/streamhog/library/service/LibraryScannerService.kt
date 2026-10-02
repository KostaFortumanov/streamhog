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
    private val mediaItemService: MediaItemService,
) {

    val logger = loggerFor<LibraryScannerService>()

    fun scanAllLibraries() {
        libraryService.findAllLibraries().forEach(::scanLibrary)
    }

    fun scanLibrary(library: Library, forceImageUpdate: Boolean = false) {
        directoryPaths(library).forEach { path ->
            // TODO handle exceptions if one fails. Parallel scan?
            val [videoFiles, subtitlesPerVideo] = findVideoFiles(path, fileWalkDepth(library))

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

        libraryService.updateThumbnailAndDateRefreshed(library, forceImageUpdate)
    }

    fun scanTvShowFolder(library: Library, tvShowPath: Path, seasonNumber: Int? = null) {
        if (!tvShowPath.isDirectory()) {
            logger.warn("Tv show path [{}] is not a directory", tvShowPath)
            return
        }

        val [videoFiles, subtitlesPerVideo] = findVideoFiles(tvShowPath, fileWalkDepth(library) - 1)
        scanTvShow(
            tvShowPath = tvShowPath,
            episodePaths = videoFiles,
            subtitlesPerVideo = subtitlesPerVideo,
            library = library,
            seasonNumber = seasonNumber,
        )
    }

    fun rescanMediaItemFile(library: Library, mediaItemPath: Path) {
        val parent = mediaItemPath.parent
        if (!mediaItemPath.isRegularFile() || parent == null) {
            logger.warn("Media item path [{}] is not a file", mediaItemPath)
            return
        }

        val subtitleFiles = Files.list(parent).use { stream ->
            stream.filter { it.isRegularFile() && it.extension in FileExtensions.SUBTITLE_EXTENSIONS }.toList()
        }
        val subtitlesPerVideo = subtitleService.matchSubtitles(listOf(mediaItemPath), subtitleFiles)
        mediaItemService.scanAndSaveMediaItem(mediaItemPath, subtitlesPerVideo[mediaItemPath].orEmpty(), library)
    }

    private fun findVideoFiles(path: Path, depth: Int): Pair<List<Path>, Map<Path, List<Path>>> {
        val files = Files.walk(path, depth).use { stream ->
            stream.filter { it.isRegularFile() }.toList()
        }
        val videoFiles = files.filter { it.extension in FileExtensions.VIDEO_EXTENSIONS }
        val subtitlesFiles = files.filter { it.extension in FileExtensions.SUBTITLE_EXTENSIONS }
        return videoFiles to subtitleService.matchSubtitles(videoFiles, subtitlesFiles)
    }

    private fun scanTvShow(
        tvShowPath: Path,
        episodePaths: List<Path>,
        subtitlesPerVideo: Map<Path, List<Path>>,
        library: Library,
        seasonNumber: Int? = null,
    ) {
        val tvShow = tvShowScanService.scanTvShow(tvShowPath, library)

        val episodePathsAndNumbering = tvShowScanService.parseEpisodesNumbering(tvShowPath, episodePaths)
            .filterValues { seasonNumber == null || it.season == seasonNumber }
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
