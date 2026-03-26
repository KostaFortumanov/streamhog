package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.alsoIfFalse
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.FileExtensions
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.LibraryType
import me.fortumanov.streamhog.library.repository.LibraryRepository
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

@Service
class LibraryScannerService(
    private val libraryRepository: LibraryRepository,
    private val movieScanService: MovieScanService,
    private val tvShowScanService: TvShowScanService,
) {

    val logger = loggerFor<LibraryScannerService>()

    fun scanAllLibraries() {
        libraryRepository.findAll().forEach(::scanLibrary)
    }

    fun scanLibrary(library: Library) {
        directoryPaths(library).forEach { path ->
            Files.walk(path, fileWalkDepth(library)).use { stream ->
                // TODO handle exceptions if one fails. Parallel scan?
                val videoFiles = stream.filter { it.isRegularFile() && it.extension in FileExtensions.VIDEO_EXTENSIONS }
                when (library.type) {
                    LibraryType.MOVIES -> videoFiles.forEach { movieScanService.scanMovie(it, library) }
                    LibraryType.TV_SHOWS -> groupByTvShowFolder(
                        libraryPath = path,
                        episodePaths = videoFiles.toList()
                    ).forEach { [tvShowPath, episodePaths] -> scanTvShow(tvShowPath, episodePaths, library) }
                }
            }
        }
    }

    private fun scanTvShow(tvShowPath: Path, episodePaths: List<Path>, library: Library) {
        val tvShow = tvShowScanService.scanTvShow(tvShowPath, library)

        val episodePathsAndNumbering = tvShowScanService.parseEpisodesNumbering(tvShowPath, episodePaths)
        val seasonMap = tvShowScanService.scanSeasons(tvShow, episodePathsAndNumbering.values.toList())

        episodePathsAndNumbering.forEach { episodePath, (season, episode) ->
            tvShowScanService.scanEpisode(
                tvShow = tvShow,
                episodePath = episodePath,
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
