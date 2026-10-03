package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.repository.LibraryCleanupRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.nio.file.Files
import java.nio.file.Path

@Service
class LibraryDeletionService(
    private val repository: LibraryCleanupRepository,
    private val transactionTemplate: TransactionTemplate,
) {

    private val logger = loggerFor<LibraryDeletionService>()

    @CacheEvict(CacheKeys.IMAGE_BY_ID, allEntries = true)
    fun delete(library: Library) {
        logger.info("Deleting library [{}]", library.title)
        val imagePaths = transactionTemplate.execute { deleteInTransaction(library) }

        imagePaths.forEach { path ->
            runCatching { Files.deleteIfExists(Path.of(path)) }.onFailure {
                logger.warn("Deleting image [{}] failed with error [{}]", path, it.message)
            }
        }
        logger.info("Deleted library [{}] and [{}] images", library.title, imagePaths.size)
    }

    private fun deleteInTransaction(library: Library): List<String> = with(repository) {
        val libraryId = library.id
        val tvShowIds = findTvShowIds(libraryId)
        val imageIds = findMediaImageIds(libraryId).toMutableSet()
        library.image?.takeIf { library.customImage }?.let { imageIds += it.id }

        deleteLibrary(libraryId)

        val removedTvShowIds = if (tvShowIds.isEmpty()) emptyList() else findTvShowIdsWithoutMedia(tvShowIds)
        if (removedTvShowIds.isNotEmpty()) {
            imageIds += findTvShowImageIds(removedTvShowIds)
            deleteTvShows(removedTvShowIds)
        }

        imageIds.chunked(IMAGE_CHUNK_SIZE).flatMap { chunk ->
            findImagePaths(chunk).also { deleteImages(chunk) }
        }
    }

    companion object {

        private const val IMAGE_CHUNK_SIZE = 500
    }
}
