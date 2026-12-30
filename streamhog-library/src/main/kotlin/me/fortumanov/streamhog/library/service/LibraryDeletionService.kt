package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.event.LibrariesChangedEvent
import me.fortumanov.streamhog.library.repository.LibraryCleanupRepository
import me.fortumanov.streamhog.library.repository.MediaItemLibraryRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.nio.file.Files
import java.nio.file.Path

@Service
class LibraryDeletionService(
    private val repository: LibraryCleanupRepository,
    private val mediaItemLibraryRepository: MediaItemLibraryRepository,
    private val transactionTemplate: TransactionTemplate,
    private val eventPublisher: ApplicationEventPublisher,
) {

    private val logger = loggerFor<LibraryDeletionService>()

    @CacheEvict(
        cacheNames = [
            CacheKeys.IMAGE_BY_ID,
            CacheKeys.LIBRARY_FILTER_OPTIONS,
            CacheKeys.USER_BY_USERNAME,
            CacheKeys.SESSION_BY_TOKEN,
        ],
        allEntries = true,
    )
    fun delete(library: Library) {
        logger.info("Deleting library [{}]", library.title)
        val imagePaths = transactionTemplate.execute { deleteInTransaction(library) }

        deleteImageFiles(imagePaths)
        logger.info("Deleted library [{}] and [{}] images", library.title, imagePaths.size)
        eventPublisher.publishEvent(LibrariesChangedEvent)
    }

    @CacheEvict(cacheNames = [CacheKeys.IMAGE_BY_ID, CacheKeys.LIBRARY_FILTER_OPTIONS], allEntries = true)
    fun removeMediaItems(library: Library, mediaItemIds: Collection<Long>) {
        if (mediaItemIds.isEmpty()) return

        val [deletedCount, imagePaths] = mediaItemIds.chunked(CHUNK_SIZE)
            .fold(0 to emptyList<String>()) { [deleted, paths], chunk ->
                transactionTemplate.execute {
                    mediaItemLibraryRepository.deleteByLibraryIdAndMediaItemIds(library.id, chunk)
                    val withoutLibrary = mediaItemLibraryRepository.findMediaItemIdsWithoutLibrary(chunk)
                    val chunkPaths = if (withoutLibrary.isEmpty()) {
                        emptyList()
                    } else {
                        deleteMediaItemsInTransaction(withoutLibrary)
                    }
                    deleted + withoutLibrary.size to paths + chunkPaths
                }
            }

        deleteImageFiles(imagePaths)
        logger.info(
            "Removed [{}] media items from library [{}], deleted [{}] of them and [{}] images",
            mediaItemIds.size,
            library.title,
            deletedCount,
            imagePaths.size,
        )
    }

    private fun deleteInTransaction(library: Library): List<String> {
        val mediaImagePaths = mediaItemLibraryRepository.findMediaItemIdsOnlyInLibrary(library.id)
            .chunked(CHUNK_SIZE)
            .flatMap(::deleteMediaItemsInTransaction)
        val libraryImageIds = listOfNotNull(library.image?.takeIf { library.customImage }?.id)

        repository.deleteLibrary(library.id)

        return mediaImagePaths + deleteImageRows(libraryImageIds)
    }

    private fun deleteMediaItemsInTransaction(mediaItemIds: List<Long>): List<String> = with(repository) {
        val seasonIds = findSeasonIdsByMediaItemIds(mediaItemIds)
        val tvShowIds = findTvShowIdsByMediaItemIds(mediaItemIds)
        val mediaImageIds = findMediaImageIdsByMediaItemIds(mediaItemIds)

        deleteMediaItems(mediaItemIds)

        val seasonImageIds = deleteSeasonsWithoutMedia(seasonIds)
        val tvShowImageIds = deleteTvShowsWithoutMedia(tvShowIds)

        deleteImageRows(
            buildSet {
                addAll(mediaImageIds)
                addAll(seasonImageIds)
                addAll(tvShowImageIds)
            }
        )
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
