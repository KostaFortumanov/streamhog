package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.LibraryType
import org.mockito.Mockito.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.createDirectories
import kotlin.io.path.createFile
import kotlin.io.path.deleteExisting
import kotlin.io.path.writeText

class LibraryWatcherServiceTest : FunSpec({

    val scanTimeout = 10_000L

    fun library(id: Long, type: LibraryType, root: Path) = Library(
        id = id,
        title = "Library $id",
        slug = "library-$id",
        type = type,
        sort = 0,
        paths = listOf(root.absolutePathString()),
        image = null,
        dateLastRefreshed = null,
    )

    class Fixture(val movies: Library, val tvShows: Library, val scanner: LibraryScannerService) {
        val moviesRoot: Path = Path.of(movies.paths.single())
        val tvRoot: Path = Path.of(tvShows.paths.single())
    }

    fun withWatcher(setup: (moviesRoot: Path, tvRoot: Path) -> Unit = { _, _ -> }, block: Fixture.() -> Unit) {
        val tempDir = Files.createTempDirectory("watcher-test")
        val moviesRoot = tempDir.resolve("movies").createDirectories()
        val tvRoot = tempDir.resolve("tv").createDirectories()
        setup(moviesRoot, tvRoot)

        val movies = library(1, LibraryType.MOVIES, moviesRoot)
        val tvShows = library(2, LibraryType.TV_SHOWS, tvRoot)
        val libraryService = mock<LibraryService>()
        `when`(libraryService.findAllLibraries()).thenReturn(listOf(movies, tvShows))
        `when`(libraryService.findLibraryById(1)).thenReturn(movies)
        `when`(libraryService.findLibraryById(2)).thenReturn(tvShows)
        val configuration = mock<LibraryConfiguration>()
        `when`(configuration.watchForChanges).thenReturn(true)
        `when`(configuration.watchDelaySeconds).thenReturn(1)
        val scanner = mock<LibraryScannerService>()

        val watcher = LibraryWatcherService(libraryService, scanner, configuration)
        watcher.start()
        try {
            Thread.sleep(500)
            Fixture(movies, tvShows, scanner).block()
        } finally {
            watcher.stop()
            tempDir.toFile().deleteRecursively()
        }
    }

    test("scans the movie folder of a new movie") {
        withWatcher(setup = { moviesRoot, _ -> moviesRoot.resolve("Movie (2020)").createDirectories() }) {
            moviesRoot.resolve("Movie (2020)").resolve("Movie (2020).mkv").createFile()

            verify(scanner, timeout(scanTimeout)).scanChangedEntry(movies, moviesRoot, moviesRoot.resolve("Movie (2020)"))
        }
    }

    test("scans a movie file in the library root when it's deleted") {
        withWatcher(setup = { moviesRoot, _ -> moviesRoot.resolve("Movie.mkv").createFile() }) {
            moviesRoot.resolve("Movie.mkv").deleteExisting()

            verify(scanner, timeout(scanTimeout)).scanChangedEntry(movies, moviesRoot, moviesRoot.resolve("Movie.mkv"))
        }
    }

    test("scans the tv show folder of a changed subtitle in a season folder") {
        withWatcher(setup = { _, tvRoot -> tvRoot.resolve("Show").resolve("Season 1").createDirectories() }) {
            tvRoot.resolve("Show").resolve("Season 1").resolve("Show S01E01.en.srt").writeText("1")

            verify(scanner, timeout(scanTimeout)).scanChangedEntry(tvShows, tvRoot, tvRoot.resolve("Show"))
        }
    }

    test("waits until a folder stops changing and scans it once") {
        withWatcher(setup = { moviesRoot, _ -> moviesRoot.resolve("Movie").createDirectories() }) {
            val video = moviesRoot.resolve("Movie").resolve("Movie.mkv")
            repeat(4) {
                video.writeText("part $it")
                Thread.sleep(400)
            }

            verify(scanner, timeout(scanTimeout)).scanChangedEntry(movies, moviesRoot, moviesRoot.resolve("Movie"))
            Thread.sleep(2_000)
            verify(scanner, times(1)).scanChangedEntry(movies, moviesRoot, moviesRoot.resolve("Movie"))
        }
    }

    test("watches folders created after starting") {
        withWatcher {
            val season = tvRoot.resolve("New Show").resolve("Season 1").createDirectories()
            verify(scanner, timeout(scanTimeout)).scanChangedEntry(tvShows, tvRoot, tvRoot.resolve("New Show"))
            clearInvocations(scanner)

            season.resolve("New Show S01E01.mkv").createFile()

            verify(scanner, timeout(scanTimeout)).scanChangedEntry(tvShows, tvRoot, tvRoot.resolve("New Show"))
        }
    }

    test("ignores files that aren't videos or subtitles") {
        withWatcher(setup = { moviesRoot, _ -> moviesRoot.resolve("Movie").createDirectories() }) {
            moviesRoot.resolve("Movie").resolve("movie.nfo").writeText("info")

            Thread.sleep(2_500)
            verify(scanner, never()).scanChangedEntry(movies, moviesRoot, moviesRoot.resolve("Movie"))
        }
    }

    test("waits for a running library scan") {
        withWatcher(setup = { moviesRoot, _ -> moviesRoot.resolve("Movie").createDirectories() }) {
            `when`(scanner.isScanning(1)).thenReturn(true)
            moviesRoot.resolve("Movie").resolve("Movie.mkv").createFile()

            Thread.sleep(2_500)
            verify(scanner, never()).scanChangedEntry(movies, moviesRoot, moviesRoot.resolve("Movie"))

            `when`(scanner.isScanning(1)).thenReturn(false)
            verify(scanner, timeout(scanTimeout)).scanChangedEntry(movies, moviesRoot, moviesRoot.resolve("Movie"))
        }
    }
})
