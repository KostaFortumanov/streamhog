package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.api.AppDataStorageResponse
import me.fortumanov.streamhog.library.domain.api.LibraryStorageResponse
import me.fortumanov.streamhog.library.domain.api.StorageResponse
import me.fortumanov.streamhog.library.domain.api.StorageVolumeResponse
import me.fortumanov.streamhog.library.repository.LibraryRepository
import org.springframework.stereotype.Service
import java.io.IOException
import java.nio.file.*

@Service
class StorageService(
    private val libraryRepository: LibraryRepository,
    private val libraryConfiguration: LibraryConfiguration,
    private val transcodingConfiguration: TranscodingConfiguration,
) {

    private val logger = loggerFor<StorageService>()

    fun findStorage(): StorageResponse {
        val appDirectories = listOf(
            "Metadata and images" to libraryConfiguration.metadataDirectory,
            "Cache" to transcodingConfiguration.cacheDirectory,
            "Transcodes" to transcodingConfiguration.directory,
        ).map { [name, path] -> name to path.toAbsolutePath().normalize() }
        val libraryPaths = libraryRepository.findAll().flatMap { it.paths }.map(Path::of).distinct()
        val existingAppDirectories = appDirectories.map { it.second }.filter { Files.isDirectory(it) }

        val storeByPath = (libraryPaths + existingAppDirectories).distinct().associateWith(::findFileStore)

        return StorageResponse(
            volumes = storeByPath.entries
                .mapNotNull { entry -> entry.value?.let { it to entry.key } }
                .groupBy({ it.first }, { it.second })
                .mapNotNull { toVolume(it.key, it.value) }
                .sortedBy { it.mountPoint },
            libraries = libraryRepository.findStorage().map {
                LibraryStorageResponse(
                    libraryId = it.libraryId,
                    title = it.title,
                    fileCount = it.fileCount,
                    sizeBytes = it.sizeBytes,
                )
            },
            appData = appDirectories.map { [name, path] ->
                AppDataStorageResponse(name = name, path = path.toString(), sizeBytes = directorySize(path))
            },
            unavailablePaths = storeByPath.filterValues { it == null }.keys.map(Path::toString),
        )
    }

    private fun findFileStore(path: Path): FileStore? = try {
        Files.getFileStore(path)
    } catch (e: IOException) {
        logger.warn("Can't read storage of [{}]: {}", path, e.toString())
        null
    }

    private fun toVolume(store: FileStore, paths: List<Path>): StorageVolumeResponse? = try {
        StorageVolumeResponse(
            mountPoint = mountPoint(store, paths.first().toRealPath()).toString(),
            totalBytes = store.totalSpace,
            freeBytes = store.usableSpace,
            paths = paths.map(Path::toString),
        )
    } catch (e: IOException) {
        logger.warn("Can't read storage of [{}]: {}", store, e.toString())
        null
    }

    private fun mountPoint(store: FileStore, path: Path): Path =
        generateSequence(path) { it.parent }
            .takeWhile { findFileStore(it) == store }
            .lastOrNull() ?: path

    private fun directorySize(directory: Path): Long = directory.toFile().walk()
        .onEnter { it.toPath() == directory || !Files.isSymbolicLink(it.toPath()) }
        .filter { it.isFile && !Files.isSymbolicLink(it.toPath()) }
        .sumOf { it.length() }
}
