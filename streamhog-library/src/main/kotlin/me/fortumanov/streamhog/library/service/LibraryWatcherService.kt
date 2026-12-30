package me.fortumanov.streamhog.library.service

import jakarta.annotation.PreDestroy
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.library.domain.FileExtensions
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.event.LibrariesChangedEvent
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Service
import org.springframework.transaction.event.TransactionalEventListener
import java.io.IOException
import java.nio.file.*
import java.nio.file.StandardWatchEventKinds.*
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.io.path.extension
import kotlin.io.path.isDirectory

@Service
class LibraryWatcherService(
    private val libraryService: LibraryService,
    private val libraryScannerService: LibraryScannerService,
    private val libraryConfiguration: LibraryConfiguration,
) {

    private val logger = loggerFor<LibraryWatcherService>()

    private val changedEntries = ConcurrentHashMap<ChangedLibraryEntry, Instant>()
    private val overflowedLibraryIds = ConcurrentHashMap.newKeySet<Long>()
    private val librariesChanged = AtomicBoolean(true)

    private val worker = Executors.newSingleThreadScheduledExecutor(
        Thread.ofPlatform().name("library-watcher-scan").daemon().factory()
    )

    @Volatile
    private var watcherThread: Thread? = null

    private var watchService: WatchService? = null
    private val watchedDirectories = mutableMapOf<WatchKey, MutableSet<WatchedDirectory>>()
    private var libraryRoots = emptyList<WatchedDirectory>()
    private val registeredRoots = mutableSetOf<WatchedDirectory>()
    private var lastRootCheck = Instant.EPOCH

    @EventListener(ApplicationReadyEvent::class)
    fun start() {
        if (watcherThread != null) return

        watcherThread = Thread.ofPlatform().name("library-watcher").daemon().start(::watch)
        worker.scheduleWithFixedDelay(::scanChangedEntries, 1, 1, TimeUnit.SECONDS)
    }

    @PreDestroy
    fun stop() {
        watcherThread?.interrupt()
        watcherThread = null
        worker.shutdownNow()
    }

    @TransactionalEventListener(LibrariesChangedEvent::class, fallbackExecution = true)
    fun onLibrariesChanged() {
        librariesChanged.set(true)
    }

    private fun watch() {
        try {
            while (!Thread.currentThread().isInterrupted) {
                try {
                    val service = reconcile()
                    if (service == null) {
                        Thread.sleep(POLL_INTERVAL.toMillis())
                        continue
                    }
                    service.poll(POLL_INTERVAL.toMillis(), TimeUnit.MILLISECONDS)?.let(::handleEvents)
                } catch (e: InterruptedException) {
                    throw e
                } catch (_: ClosedWatchServiceException) {
                    closeWatchService()
                } catch (e: Exception) {
                    logger.error("Watching libraries failed with error [{}]", e.message, e)
                    Thread.sleep(POLL_INTERVAL.toMillis())
                }
            }
        } catch (_: InterruptedException) {
            // Stopped
        } finally {
            closeWatchService()
        }
    }

    private fun reconcile(): WatchService? {
        if (!libraryConfiguration.watchForChanges) {
            if (watchService != null) {
                logger.info("Stopped watching libraries for changes")
                closeWatchService()
                librariesChanged.set(true)
            }
            return null
        }

        if (librariesChanged.getAndSet(false) || watchService == null) {
            closeWatchService()
            watchService = FileSystems.getDefault().newWatchService()
            libraryRoots = libraryService.findAllLibraries().flatMap(::rootsOf)
            lastRootCheck = Instant.EPOCH
            logger.info("Watching [{}] library paths for changes", libraryRoots.size)
        }

        val now = Instant.now()
        if (Duration.between(lastRootCheck, now) >= ROOT_CHECK_INTERVAL) {
            lastRootCheck = now
            libraryRoots
                .filter { it !in registeredRoots && it.libraryRoot.isDirectory() }
                .forEach { root ->
                    registerTree(root.libraryRoot, root)
                    registeredRoots += root
                }
        }
        return watchService
    }

    private fun rootsOf(library: Library): List<WatchedDirectory> = library.paths.map {
        WatchedDirectory(
            libraryId = library.id,
            libraryType = library.type,
            libraryRoot = Path.of(it),
            depth = 0,
        )
    }

    private fun registerTree(directory: Path, watched: WatchedDirectory) {
        val service = watchService ?: return
        val maxDepth = watched.libraryType.scanDepth - 1 - watched.depth
        if (maxDepth < 0) return

        runCatching {
            Files.walk(directory, maxDepth).use { stream ->
                stream.filter { it.isDirectory() }.forEach { subdirectory ->
                    val key = subdirectory.register(service, ENTRY_CREATE, ENTRY_DELETE, ENTRY_MODIFY)
                    val depthBelow = if (subdirectory == directory) 0 else directory.relativize(subdirectory).nameCount
                    watchedDirectories.getOrPut(key) { mutableSetOf() } += watched.copy(depth = watched.depth + depthBelow)
                }
            }
        }.onFailure {
            if (it is IOException && it.message?.contains("inotify", ignoreCase = true) == true) {
                logger.warn(
                    "Watching [{}] failed, raise fs.inotify.max_user_watches to watch every library folder",
                    directory,
                    it,
                )
            } else {
                logger.warn("Watching [{}] failed with error [{}]", directory, it.message, it)
            }
        }
    }

    private fun handleEvents(key: WatchKey) {
        val directory = key.watchable() as Path
        val watched = watchedDirectories[key].orEmpty().toList()

        key.pollEvents().forEach { event ->
            if (event.kind() == OVERFLOW) {
                logger.warn("Missed changes in [{}], scanning its library", directory)
                watched.forEach { overflowedLibraryIds += it.libraryId }
            } else {
                val child = directory.resolve(event.context() as Path)
                watched.forEach { onChange(it, child, event.kind()) }
            }
        }

        if (!key.reset()) {
            watchedDirectories.remove(key)
            registeredRoots.removeAll(watched.filter { it.depth == 0 }.toSet())
        }
    }

    private fun onChange(parent: WatchedDirectory, child: Path, kind: WatchEvent.Kind<*>) {
        val isDirectory = child.isDirectory()
        if (kind == ENTRY_CREATE && isDirectory) {
            registerTree(child, parent.copy(depth = parent.depth + 1))
        }

        val relevant = when {
            kind == ENTRY_DELETE -> true
            // a folder is also modified when any file is added to it, relevant files have their own events
            isDirectory -> kind == ENTRY_CREATE
            else -> child.extension in WATCHED_EXTENSIONS
        }
        if (relevant) {
            val root = parent.libraryRoot
            val entry = root.resolve(root.relativize(child).getName(0))
            changedEntries[ChangedLibraryEntry(parent.libraryId, root, entry)] = Instant.now()
        }
    }

    private fun closeWatchService() {
        try {
            watchService?.close()
        } catch (e: Exception) {
            logger.debug("Closing the library watch service failed", e)
        }
        watchService = null
        watchedDirectories.clear()
        registeredRoots.clear()
    }

    private fun scanChangedEntries() {
        try {
            scanOverflowedLibraries()

            val delay = Duration.ofSeconds(libraryConfiguration.watchDelaySeconds)
            val now = Instant.now()
            changedEntries.entries
                .filter { Duration.between(it.value, now) >= delay }
                .sortedBy { it.value }
                .forEach { [entry, changedAt] ->
                    if (!libraryScannerService.isScanning(entry.libraryId) && changedEntries.remove(entry, changedAt)) {
                        scanChangedEntry(entry)
                    }
                }
        } catch (e: Exception) {
            logger.error("Scanning changed library folders failed with error [{}]", e.message, e)
        }
    }

    private fun scanOverflowedLibraries() {
        overflowedLibraryIds.toList().forEach { libraryId ->
            if (!libraryScannerService.isScanning(libraryId) && overflowedLibraryIds.remove(libraryId)) {
                changedEntries.keys.removeIf { it.libraryId == libraryId }
                libraryService.findLibraryById(libraryId)?.let { libraryScannerService.scanLibrary(it) }
            }
        }
    }

    private fun scanChangedEntry(changed: ChangedLibraryEntry) {
        val library = libraryService.findLibraryById(changed.libraryId)
        if (library == null || library.paths.none { Path.of(it) == changed.libraryRoot }) return

        logger.info("Scanning changed [{}] in library [{}]", changed.entry, library.title)
        runCatching { libraryScannerService.scanChangedEntry(library, changed.libraryRoot, changed.entry) }.onFailure {
            logger.error("Scanning changed [{}] failed with error [{}]", changed.entry, it.message, it)
        }
    }

    companion object {

        private val POLL_INTERVAL = Duration.ofSeconds(1)
        private val ROOT_CHECK_INTERVAL = Duration.ofSeconds(30)
        private val WATCHED_EXTENSIONS = FileExtensions.VIDEO_EXTENSIONS + FileExtensions.SUBTITLE_EXTENSIONS
    }
}
