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

    @CacheEvict(cacheNames = [CacheKeys.IMAGE_BY_ID, CacheKeys.LIBRARY_FILTER_OPTIONS], allEntries = true)
    fun delete(library: Library) {
        logger.info("Deleting library [{}]", library.title)
        val imagePaths = transactionTemplate.execute { deleteInTransaction(library) }

        deleteImageFiles(imagePaths)
        logger.info("Deleted library [{}] and [{}] images", library.title, imagePaths.size)
    }

    @CacheEvict(cacheNames = [CacheKeys.IMAGE_BY_ID, CacheKeys.LIBRARY_FILTER_OPTIONS], allEntries = true)
    fun deleteMediaItems(mediaItemIds: Collection<Long>) {
        if (mediaItemIds.isEmpty()) return

        val imagePaths = mediaItemIds.chunked(CHUNK_SIZE).flatMap { chunk ->
            transactionTemplate.execute { deleteMediaItemsInTransaction(chunk) }
        }

        deleteImageFiles(imagePaths)
        logger.info("Deleted [{}] media items and [{}] images", mediaItemIds.size, imagePaths.size)
    }

    private fun deleteInTransaction(library: Library): List<String> = with(repository) {
        val libraryId = library.id
        val tvShowIds = findTvShowIds(libraryId)
        val mediaImageIds = findMediaImageIds(libraryId)
        val libraryImageIds = listOfNotNull(library.image?.takeIf { library.customImage }?.id)

        deleteLibrary(libraryId)

        val tvShowImageIds = deleteTvShowsWithoutMedia(tvShowIds)
        deleteImageRows((mediaImageIds + libraryImageIds + tvShowImageIds).toSet())
    }

    private fun deleteMediaItemsInTransaction(mediaItemIds: List<Long>): List<String> = with(repository) {
        val seasonIds = findSeasonIdsByMediaItemIds(mediaItemIds)
        val tvShowIds = findTvShowIdsByMediaItemIds(mediaItemIds)
        val mediaImageIds = findMediaImageIdsByMediaItemIds(mediaItemIds)

        deleteMediaItems(mediaItemIds)

        val seasonImageIds = deleteSeasonsWithoutMedia(seasonIds)
        val tvShowImageIds = deleteTvShowsWithoutMedia(tvShowIds)
        deleteImageRows((mediaImageIds + seasonImageIds + tvShowImageIds).toSet())
    }

    private fun deleteSeasonsWithoutMedia(seasonIds: List<Long>): List<Long> = with(repository) {
        val removedSeasonIds = if (seasonIds.isEmpty()) emptyList() else findSeasonIdsWithoutMedia(seasonIds)
        if (removedSeasonIds.isEmpty()) return emptyList()

        findSeasonImageIds(removedSeasonIds).also { deleteSeasons(removedSeasonIds) }
    }

    private fun deleteTvShowsWithoutMedia(tvShowIds: List<Long>): List<Long> = with(repository) {
        val removedTvShowIds = if (tvShowIds.isEmpty()) emptyList() else findTvShowIdsWithoutMedia(tvShowIds)
        if (removedTvShowIds.isEmpty()) return emptyList()

        findTvShowImageIds(removedTvShowIds).also { deleteTvShows(removedTvShowIds) }
    }

    private fun deleteImageRows(imageIds: Collection<Long>): List<String> =
        imageIds.chunked(CHUNK_SIZE).flatMap { chunk ->
            repository.findImagePaths(chunk).also { repository.deleteImages(chunk) }
        }

    private fun deleteImageFiles(imagePaths: List<String>) = imagePaths.forEach { path ->
        runCatching { Files.deleteIfExists(Path.of(path)) }.onFailure {
            logger.warn("Deleting image [{}] failed with error [{}]", path, it.message)
        }
    }

    companion object {

        private const val CHUNK_SIZE = 500
    }
}
