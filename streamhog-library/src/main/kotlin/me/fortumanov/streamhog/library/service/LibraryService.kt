package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.formatDuration
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.commons.util.progress
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.api.LibraryFilterOptionsResponse
import me.fortumanov.streamhog.library.domain.api.LibraryItemResponse
import me.fortumanov.streamhog.library.domain.api.RecentlyAddedSectionResponse
import me.fortumanov.streamhog.library.event.LibrariesChangedEvent
import me.fortumanov.streamhog.library.repository.LibraryItemSpecifications
import me.fortumanov.streamhog.library.repository.LibraryItemViewRepository
import me.fortumanov.streamhog.library.repository.LibraryRepository
import me.fortumanov.streamhog.library.repository.UserLibraryAccessRepository
import me.fortumanov.streamhog.library.repository.UserLibraryOrderRepository
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.cache.annotation.Cacheable
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.domain.Specification
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.nio.file.Path
import java.time.LocalDateTime
import kotlin.io.path.isDirectory
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

@Service
class LibraryService(
    private val repository: LibraryRepository,
    private val libraryItemViewRepository: LibraryItemViewRepository,
    private val userLibraryOrderRepository: UserLibraryOrderRepository,
    private val userLibraryAccessRepository: UserLibraryAccessRepository,
    private val imageUrlService: ImageUrlService,
    private val imageDownloadService: ImageDownloadService,
    private val mapper: Mapper,
    private val libraryConfiguration: LibraryConfiguration,
    private val eventPublisher: ApplicationEventPublisher,
) {

    private val logger = loggerFor<LibraryService>()

    fun findAllLibraries(): List<Library> = repository.findAll()

    fun findLibraryById(id: Long): Library? = repository.findByIdOrNull(id)

    fun findLibrariesForUser(userId: Long): List<Library> {
        val userOrder = userLibraryOrderRepository.findByUserId(userId).associate { it.libraryId to it.sort }
        val accessibleIds = userLibraryAccessRepository.findLibraryIds(userId)
        return repository.findAll().filter { it.id in accessibleIds }.sortedBy { userOrder[it.id] ?: Int.MAX_VALUE }
    }

    @Transactional
    fun saveUserLibraryOrder(userId: Long, ids: List<Long>) {
        require(ids.toSet() == userLibraryAccessRepository.findLibraryIds(userId) && ids.size == ids.toSet().size) {
            "Library order must contain every library once"
        }
        userLibraryOrderRepository.deleteByUserId(userId)
        userLibraryOrderRepository.saveAll(
            ids.mapIndexed { index, id -> UserLibraryOrder(userId = userId, libraryId = id, sort = index) }
        )
    }

    @Transactional
    fun resetUserLibraryOrder(userId: Long) {
        userLibraryOrderRepository.deleteByUserId(userId)
    }

    fun findLibraryBySlug(slug: String): Library? = repository.findBySlug(slug)

    @Transactional
    fun createLibrary(title: String, type: LibraryType, paths: List<String>): Library {
        val trimmedTitle = validateLibrary(title, type, paths)
        val slug = uniqueSlug(trimmedTitle, null)
        logger.info("Creating library [{}] with paths {}", trimmedTitle, paths)
        return repository.save(
            Library(
                id = 0L,
                title = trimmedTitle,
                slug = slug,
                type = type,
                sort = (repository.findAll().maxOfOrNull { it.sort } ?: -1) + 1,
                paths = paths.map(String::trim).distinct(),
                image = null,
                dateLastRefreshed = null,
            )
        ).also { eventPublisher.publishEvent(LibrariesChangedEvent) }
    }

    @Transactional
    fun updateLibrary(library: Library, title: String, paths: List<String>): Library {
        val trimmedTitle = validateLibrary(title, library.type, paths, library.id)
        logger.info("Updating library [{}] with paths {}", trimmedTitle, paths)
        return repository.save(
            library.copy(
                title = trimmedTitle,
                slug = if (trimmedTitle == library.title) library.slug else uniqueSlug(trimmedTitle, library.id),
                paths = paths.map(String::trim).distinct(),
            )
        ).also { eventPublisher.publishEvent(LibrariesChangedEvent) }
    }

    @Transactional
    fun reorderLibraries(ids: List<Long>) {
        val libraries = repository.findAll().associateBy { it.id }
        require(ids.toSet() == libraries.keys) { "Library order must contain every library once" }
        ids.forEachIndexed { index, id -> repository.updateSort(id, index) }
    }

    fun findFeaturedItems(user: StreamhogUser): List<LibraryItemResponse> {
        val keys = repository.findFeaturedItemKeys(user.id)
        if (keys.isEmpty()) return emptyList()

        val items = repository.findLibraryItemsByIds(user.id, keys.map { it.id }.toSet())
            .associateBy { LibraryItemKey(it.libraryType, it.id) }
        return keys.mapNotNull { items[it] }.map(::mapToLibraryItemResponse)
    }

    fun findLibraryItems(library: Library, user: StreamhogUser, filter: LibraryItemFilter): List<LibraryItemResponse> {
        val specification = Specification.allOf(
            LibraryItemSpecifications.forLibrary(library.id, user.id),
            LibraryItemSpecifications.watchStatus(filter.watchStatus, library.type),
            LibraryItemSpecifications.genres(filter.genres, library.type),
            LibraryItemSpecifications.releaseYearBetween(filter.yearFrom, filter.yearTo),
            LibraryItemSpecifications.parentalRatingIn(filter.parentalRatings),
        )
        val sort = Sort.by(
            Sort.Order(filter.direction, filter.sort.property).nullsLast(),
            Sort.Order.asc(LibraryItemSort.TITLE.property),
        )
        return libraryItemViewRepository.findAll(specification, sort).map(::mapToLibraryItemResponse)
    }

    @Cacheable(CacheKeys.LIBRARY_FILTER_OPTIONS, key = "{#library.id, #user.id}")
    fun findLibraryFilterOptions(library: Library, user: StreamhogUser) = LibraryFilterOptionsResponse(
        libraryType = library.type,
        genres = when (library.type) {
            LibraryType.MOVIES -> libraryItemViewRepository.findMovieGenres(library.id, user.id)
            LibraryType.TV_SHOWS -> libraryItemViewRepository.findTvShowGenres(library.id, user.id)
        },
        parentalRatings = libraryItemViewRepository.findParentalRatings(library.id, user.id),
        minYear = libraryItemViewRepository.findMinReleaseDate(library.id, user.id)?.year,
        maxYear = libraryItemViewRepository.findMaxReleaseDate(library.id, user.id)?.year,
    )

    fun findLibraryItemsByTypeAndIds(
        type: LibraryType,
        ids: Collection<Long>,
        userId: Long,
    ): List<LibraryItemResponse> = repository.findLibraryItemsByTypeAndIdsOrderByReleaseDate(
        type = type,
        ids = ids,
        userId = userId
    ).distinctBy { it.id }.map(::mapToLibraryItemResponse)

    fun findRecentlyAdded(user: StreamhogUser): List<RecentlyAddedSectionResponse> =
        findLibrariesForUser(user.id).map { library ->
            RecentlyAddedSectionResponse(
                libraryId = library.id,
                libraryTitle = library.title,
                libraryType = library.type,
                items = repository.findRecentlyAdded(library.id, user.id).map(::mapToLibraryItemResponse)
            )
        }

    @Transactional
    fun updateThumbnailAndDateRefreshed(library: Library, forceImageUpdate: Boolean = false) {
        val hasCustomImage = library.customImage && library.image != null
        val shouldUpdateImage = !hasCustomImage && (forceImageUpdate || library.image == null
                || library.dateLastRefreshed?.isBefore(
            LocalDateTime.now().minusDays(libraryConfiguration.imageRefreshDays)
        ) ?: true)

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

    private fun validateLibrary(title: String, type: LibraryType, paths: List<String>, id: Long? = null): String {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Title is required" }
        require(repository.findAll().none { it.id != id && it.title.equals(trimmedTitle, ignoreCase = true) }) {
            "Library [$trimmedTitle] already exists"
        }
        require(paths.isNotEmpty()) { "At least one path is required" }
        paths.forEach { require(Path.of(it.trim()).isDirectory()) { "[$it] is not a directory" } }
        validateNoOverlapWithOtherType(type, paths, id)
        return trimmedTitle
    }

    private fun validateNoOverlapWithOtherType(type: LibraryType, paths: List<String>, id: Long?) {
        val newPaths = paths.map { Path.of(it.trim()).toAbsolutePath().normalize() }
        repository.findAll().filter { it.id != id && it.type != type }.forEach { other ->
            other.paths.map { Path.of(it).toAbsolutePath().normalize() }.forEach { otherPath ->
                newPaths.forEach { path ->
                    require(!path.startsWith(otherPath) && !otherPath.startsWith(path)) {
                        "Movie and tv show libraries can't share folders: [$path] overlaps [${other.title}]"
                    }
                }
            }
        }
    }

    private fun uniqueSlug(title: String, id: Long?): String {
        val base = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "library" }
        return generateSequence(1) { it + 1 }
            .map { if (it == 1) base else "${base}_$it" }
            .first { slug -> repository.findBySlug(slug)?.takeIf { it.id != id } == null }
    }
}
