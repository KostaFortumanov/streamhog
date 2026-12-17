package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.alsoIfFalse
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.library.domain.FileExtensions
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.LibraryType
import me.fortumanov.streamhog.library.domain.MediaItemPath
import org.slf4j.Logger
import org.springframework.cache.annotation.CacheEvict
import org.springframework.dao.ConcurrencyFailureException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.io.path.*

@Service
class LibraryScannerService(
    private val libraryService: LibraryService,
    private val movieScanService: MovieScanService,
    private val tvShowScanService: TvShowScanService,
    private val subtitleService: SubtitleService,
    private val mediaItemService: MediaItemService,
    private val libraryDeletionService: LibraryDeletionService,
    private val libraryConfiguration: LibraryConfiguration,
) {

    val logger = loggerFor<LibraryScannerService>()

    private val scanningLibraryIds = ConcurrentHashMap.newKeySet<Long>()

    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun scanLibrary(library: Library, forceImageUpdate: Boolean = false) {
        if (!scanningLibraryIds.add(library.id)) {
            logger.warn("Library [{}] is already being scanned", library.title)
            return
        }

        try {
            val walkedPaths = availableRoots(library).mapNotNull { path ->
                runCatching { path to findVideoFiles(path, library.type.scanDepth) }.onFailure {
                    logger.error(
                        "Walking library [{}] path [{}] failed with error [{}]",
                        library.title,
                        path,
                        it.message,
                        it
                    )
                }.getOrNull()
            }

            runInParallel(walkedPaths.flatMap { [path, files] -> scanTasks(library, path, files.first, files.second) })

            removeMissingMediaItems(
                library = library,
                availableRoots = walkedPaths.map { it.first },
                foundPaths = walkedPaths.flatMap { it.second.first }.map { it.absolutePathString() }.toSet(),
            )
            libraryService.findLibraryById(library.id)?.let {
                libraryService.updateThumbnailAndDateRefreshed(it, forceImageUpdate)
            }
        } finally {
            scanningLibraryIds.remove(library.id)
        }
    }

    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun scanTvShowFolder(library: Library, tvShowPath: Path, seasonNumber: Int? = null) {
        if (!tvShowPath.isDirectory()) {
            logger.warn("Tv show path [{}] is not a directory", tvShowPath)
            removeMissingMediaItems(library, availableRoots(library), emptySet(), scope = tvShowPath)
            return
        }

        val [videoFiles, subtitlesPerVideo] = findVideoFiles(tvShowPath, library.type.scanDepth - 1)
        scanTvShow(
            tvShowPath = tvShowPath,
            episodePaths = videoFiles,
            subtitlesPerVideo = subtitlesPerVideo,
            library = library,
            seasonNumber = seasonNumber,
        )
        removeMissingMediaItems(
            library = library,
            availableRoots = availableRoots(library),
            foundPaths = videoFiles.map { it.absolutePathString() }.toSet(),
            scope = tvShowPath,
        )
    }

    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun rescanMediaItemFile(library: Library, mediaItemPath: Path) {
        val parent = mediaItemPath.parent
        if (!mediaItemPath.isRegularFile() || parent == null) {
            logger.warn("Media item path [{}] is not a file", mediaItemPath)
            removeMissingMediaItems(library, availableRoots(library), emptySet(), scope = mediaItemPath)
            return
        }

        val subtitleFiles = Files.list(parent).use { stream ->
            stream.filter { it.isRegularFile() && it.extension in FileExtensions.SUBTITLE_EXTENSIONS }.toList()
        }
        val subtitlesPerVideo = subtitleService.matchSubtitles(listOf(mediaItemPath), subtitleFiles)
        mediaItemService.scanAndSaveMediaItem(mediaItemPath, subtitlesPerVideo[mediaItemPath].orEmpty(), library)
    }

    fun isScanning(libraryId: Long): Boolean = libraryId in scanningLibraryIds

    @CacheEvict(CacheKeys.LIBRARY_FILTER_OPTIONS, allEntries = true)
    fun scanChangedEntry(library: Library, libraryRoot: Path, entry: Path) {
        when (library.type) {
            LibraryType.TV_SHOWS -> if (!entry.isRegularFile()) {
                scanTvShowFolder(library, entry)
            }

            LibraryType.MOVIES -> scanMovieEntry(library, libraryRoot, entry)
        }
    }

    private fun scanMovieEntry(library: Library, libraryRoot: Path, entry: Path) {
        val [videoFiles, subtitlesPerVideo] = when {
            entry.isDirectory() -> findVideoFiles(entry, library.type.scanDepth - 1)
            libraryRoot.isDirectory() -> findVideoFiles(libraryRoot, 1)
            else -> emptyList<Path>() to emptyMap()
        }
        videoFiles.forEach {
            runWithRetry(
                ScanTask("movie [$it]") {
                    movieScanService.scanMovie(
                        moviePath = it,
                        subtitlePaths = subtitlesPerVideo[it].orEmpty(),
                        library = library,
                    )
                },
                logger,
            )
        }
        removeMissingMediaItems(
            library = library,
            availableRoots = availableRoots(library),
            foundPaths = videoFiles.map { it.absolutePathString() }.toSet(),
            scope = entry,
        )
    }

    private fun scanTasks(
        library: Library,
        libraryPath: Path,
        videoFiles: List<Path>,
        subtitlesPerVideo: Map<Path, List<Path>>,
    ): List<ScanTask<Any?>> = when (library.type) {
        LibraryType.MOVIES -> videoFiles.map {
            ScanTask("movie [$it]") {
                movieScanService.scanMovie(
                    moviePath = it,
                    subtitlePaths = subtitlesPerVideo[it].orEmpty(),
                    library = library,
                )
            }
        }

        LibraryType.TV_SHOWS -> groupByTvShowFolder(
            libraryPath = libraryPath,
            episodePaths = videoFiles,
        ).map { [tvShowPath, episodePaths] ->
            ScanTask("tv show [$tvShowPath]") {
                scanTvShow(
                    tvShowPath = tvShowPath,
                    episodePaths = episodePaths,
                    subtitlesPerVideo = subtitlesPerVideo,
                    library = library,
                )
            }
        }
    }

    private fun runInParallel(tasks: List<ScanTask<Any?>>) {
        val threadFactory = Thread.ofPlatform().name("library-scan-", 0).daemon().factory()
        Executors.newFixedThreadPool(libraryConfiguration.scanThreads, threadFactory).use { executor ->
            tasks.forEach { task -> executor.execute { runWithRetry(task, logger) } }
        }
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
        val existingTvShow = tvShowScanService.tvShowExists(tvShowPath)
        val tvShow = tvShowScanService.scanTvShow(tvShowPath, library)

        val episodePathsAndNumbering = tvShowScanService.parseEpisodesNumbering(tvShowPath, episodePaths)
            .filterValues { seasonNumber == null || it.season == seasonNumber }
        val seasonMap = tvShowScanService.scanSeasons(tvShow, episodePathsAndNumbering.values.toList())

        val scannedEpisodes = episodePathsAndNumbering.map { [episodePath, numbering] ->
            runWithRetry(
                ScanTask("episode [$episodePath]") {
                    tvShowScanService.scanEpisode(
                        tvShow = tvShow,
                        episodePath = episodePath,
                        subtitlePaths = subtitlesPerVideo[episodePath].orEmpty(),
                        season = seasonMap.getValue(numbering.season),
                        episodeNumber = numbering.episode,
                        endEpisodeNumber = numbering.endEpisode,
                        library = library,
                    )
                },
                logger,
            )
        }

        if (existingTvShow && scannedEpisodes.any { it == true }) {
            tvShowScanService.refreshTvShowStatus(tvShow)
        }
    }

    private fun removeMissingMediaItems(
        library: Library,
        availableRoots: List<Path>,
        foundPaths: Set<String>,
        scope: Path? = null,
    ) {
        val missing = findMissingMediaItems(
            mediaItems = mediaItemService.findMediaItemPathsByLibraryId(library.id),
            configuredRoots = library.paths.map { Path.of(it).toAbsolutePath() },
            availableRoots = availableRoots.map { it.toAbsolutePath() },
            foundPaths = foundPaths,
            scope = scope?.toAbsolutePath(),
        )
        if (missing.isEmpty()) return

        missing.forEach { logger.info("Removing missing media item [{}] from library [{}]", it.path, library.title) }
        libraryDeletionService.removeMediaItems(library, missing.map { it.id })
    }

    private fun availableRoots(library: Library) = library.paths
        .map { Path.of(it) }
        .filter {
            (Files.isDirectory(it) && hasEntries(it)).alsoIfFalse {
                logger.warn("Library [{}] path [{}] is not a directory or is empty", library.title, it)
            }
        }

    private fun hasEntries(directory: Path): Boolean =
        runCatching { Files.list(directory).use { it.findAny().isPresent } }.getOrDefault(false)

    private fun groupByTvShowFolder(libraryPath: Path, episodePaths: List<Path>): Map<Path, List<Path>> =
        episodePaths.mapNotNull { episodePath ->
            val showFolder = libraryPath.relativize(episodePath).getName(0)
            libraryPath.resolve(showFolder).takeIf { it.isDirectory() }?.let { it to episodePath }
        }.groupBy({ it.first }, { it.second })

    companion object {

        private const val MAX_ATTEMPTS = 3

        internal fun <T> runWithRetry(task: ScanTask<T>, logger: Logger): T? {
            for (attempt in 1..MAX_ATTEMPTS) {
                try {
                    return task.block()
                } catch (e: Exception) {
                    if (attempt < MAX_ATTEMPTS && isRetryable(e)) {
                        logger.debug("Scanning [{}] failed on attempt [{}], retrying", task.description, attempt, e)
                    } else {
                        logger.error("Scanning [{}] failed with error [{}]", task.description, e.message, e)
                        return null
                    }
                }
            }
            return null
        }

        internal fun findMissingMediaItems(
            mediaItems: List<MediaItemPath>,
            configuredRoots: List<Path>,
            availableRoots: List<Path>,
            foundPaths: Set<String>,
            scope: Path?,
        ): List<MediaItemPath> = mediaItems.filter { mediaItem ->
            val path = Path.of(mediaItem.path)
            when {
                scope != null && !path.startsWith(scope) -> false
                configuredRoots.none { path.startsWith(it) } -> true
                availableRoots.none { path.startsWith(it) } -> false
                else -> mediaItem.path !in foundPaths && path.notExists()
            }
        }

        private fun isRetryable(e: Throwable): Boolean = generateSequence(e) { it.cause }.any {
            it is DataIntegrityViolationException || it is ConcurrencyFailureException
        }
    }
}
