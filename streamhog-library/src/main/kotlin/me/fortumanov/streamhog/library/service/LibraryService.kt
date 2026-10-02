package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.formatDuration
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.commons.util.progress
import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.LibraryItemView
import me.fortumanov.streamhog.library.domain.LibraryType
import me.fortumanov.streamhog.library.domain.api.LibraryItemResponse
import me.fortumanov.streamhog.library.domain.api.RecentlyAddedSectionResponse
import me.fortumanov.streamhog.library.repository.LibraryRepository
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

@Service
class LibraryService(
    private val repository: LibraryRepository,
    private val imageUrlService: ImageUrlService,
    private val imageDownloadService: ImageDownloadService,
    private val mapper: Mapper,
) {

    private val logger = loggerFor<LibraryService>()

    fun findAllLibraries(): List<Library> = repository.findAll()

    fun findLibraryById(id: Long): Library? = repository.findByIdOrNull(id)

    fun findLibraryBySlug(slug: String): Library? = repository.findBySlug(slug)

    fun findFeaturedItems(user: StreamhogUser): List<LibraryItemResponse> =
        repository.findFeaturedItems(user.id).map(::mapToLibraryItemResponse)

    fun findLibraryItems(library: Library, user: StreamhogUser): List<LibraryItemResponse> =
        repository.findLibraryItems(library.id, user.id).map(::mapToLibraryItemResponse)

    fun findLibraryItemsByTypeAndIds(
        type: LibraryType,
        ids: Collection<Long>,
        userId: Long,
    ): List<LibraryItemResponse> = repository.findLibraryItemsByTypeAndIdsOrderByReleaseDate(
        type = type,
        ids = ids,
        userId = userId
    ).map(::mapToLibraryItemResponse)

    fun findRecentlyAdded(user: StreamhogUser): List<RecentlyAddedSectionResponse> =
        repository.findAll().map { library ->
            RecentlyAddedSectionResponse(
                libraryId = library.id,
                libraryTitle = library.title,
                libraryType = library.type,
                items = repository.findRecentlyAdded(library.id, user.id).map(::mapToLibraryItemResponse)
            )
        }

    @Transactional
    fun updateThumbnailAndDateRefreshed(library: Library, forceImageUpdate: Boolean = false) {
        // TODO config days
        // custom images are only changed by uploading or removing them, never by a refresh
        val hasCustomImage = library.customImage && library.image != null
        val shouldUpdateImage = !hasCustomImage && (forceImageUpdate || library.image == null
                || library.dateLastRefreshed?.isBefore(LocalDateTime.now().minusDays(7)) ?: true)

        val image = if (shouldUpdateImage) findRandomBackdrop(library) else library.image

        repository.updateThumbnailAndDateRefreshed(image, library.id)
        if (library.customImage && !hasCustomImage) {
            repository.updateImage(library.id, image, customImage = false)
        }
    }

    fun updateLibraryImage(library: Library, image: Image) {
        repository.updateImage(library.id, image, customImage = true)
    }

    fun replaceImage(replaced: Image, replacement: Image) {
        repository.replaceImage(replaced, replacement)
    }

    fun resetLibraryImage(library: Library) {
        if (!library.customImage) return
        repository.updateImage(library.id, findRandomBackdrop(library), customImage = false)
        library.image?.let(::deleteCustomImage)
    }

    private fun deleteCustomImage(image: Image) {
        runCatching { imageDownloadService.deleteImage(image) }.onFailure {
            logger.error("Deleting custom library image [{}] failed with error [{}]", image.path, it.message, it)
        }
    }

    private fun findRandomBackdrop(library: Library): Image? = when (library.type) {
        LibraryType.MOVIES -> findRandomImage(
            library = library,
            count = repository::countMovieBackdropImagesForLibrary,
            findImage = repository::findMovieBackdropsForLibrary,
        )

        LibraryType.TV_SHOWS -> findRandomImage(
            library = library,
            count = repository::countTvShowBackdropImagesForLibrary,
            findImage = repository::findTvShowBackdropsForLibrary,
        )
    }

    private fun findRandomImage(
        library: Library,
        count: (Long) -> Int,
        findImage: (Long, PageRequest) -> List<Image>,
    ): Image? {
        val count = count(library.id)
        return if (count > 0) {
            val randomOffset = Random.nextInt(0, count)
            findImage(library.id, PageRequest.of(randomOffset, 1)).firstOrNull()
        } else {
            null
        }
    }

    private fun mapToLibraryItemResponse(item: LibraryItemView): LibraryItemResponse = with(item) {
        fun imageUrl(imageId: Long?): String? = imageId?.let {
            when (libraryType) {
                LibraryType.MOVIES -> imageUrlService.movieImageUrl(id, it)
                LibraryType.TV_SHOWS -> imageUrlService.tvShowImageUrl(id, it)
            }
        }

        LibraryItemResponse(
            id = id,
            title = title,
            libraryType = libraryType,
            year = releaseDate?.year?.toString().orEmpty(),
            posterUrl = imageUrl(posterImageId),
            backdropUrl = imageUrl(backdropImageId),
            logoUrl = imageUrl(logoImageId),
            playMediaItemId = playMediaItemId,
            remainingItems = remainingItems,
            progressPercentage = progress(durationMillis, positionMillis, continueWatching),
            watched = watched,
            ratings = mapper.toRatingResponse(ratings),
            formattedDuration = formatDuration(durationMillis.milliseconds),
        )
    }
}
