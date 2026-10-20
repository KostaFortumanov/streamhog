package me.fortumanov.streamhog.library.repository

import jakarta.persistence.criteria.Root
import me.fortumanov.streamhog.library.domain.*
import org.springframework.data.jpa.domain.Specification
import java.time.LocalDate

object LibraryItemSpecifications {

    fun forLibrary(libraryId: Long, userId: Long) = Specification<LibraryItemView> { root, _, cb ->
        cb.and(
            cb.equal(root.get<Long>("libraryId"), libraryId),
            cb.equal(root.get<Long>("userId"), userId),
        )
    }

    fun watchStatus(status: WatchStatusFilter, libraryType: LibraryType): Specification<LibraryItemView> =
        when (status) {
            WatchStatusFilter.ALL -> Specification.unrestricted()
            else -> when (libraryType) {
                LibraryType.MOVIES -> movieWatchStatus(status)
                LibraryType.TV_SHOWS -> tvShowWatchStatus(status)
            }
        }

    fun genres(names: List<String>, libraryType: LibraryType): Specification<LibraryItemView> =
        if (names.isEmpty()) Specification.unrestricted() else Specification { root, query, cb ->
            val subquery = query.subquery(Long::class.java)
            val genre: Root<*> = when (libraryType) {
                LibraryType.MOVIES -> subquery.from(MovieGenre::class.java)
                LibraryType.TV_SHOWS -> subquery.from(TvShowGenre::class.java)
            }
            val ownerId = genre.get<Any>(
                when (libraryType) {
                    LibraryType.MOVIES -> "movie"
                    LibraryType.TV_SHOWS -> "tvShow"
                }
            ).get<Long>("id")
            subquery.select(ownerId).where(
                cb.equal(ownerId, root.get<Long>("id")),
                genre.get<Genre>("genre").get<String>("name").`in`(names),
            )
            cb.exists(subquery)
        }

    fun releaseYearBetween(from: Int?, to: Int?) = Specification<LibraryItemView> { root, _, cb ->
        val releaseDate = root.get<LocalDate>("releaseDate")
        cb.and(
            *listOfNotNull(
                from?.let { cb.greaterThanOrEqualTo(releaseDate, LocalDate.of(it, 1, 1)) },
                to?.let { cb.lessThanOrEqualTo(releaseDate, LocalDate.of(it, 12, 31)) },
            ).toTypedArray()
        )
    }

    fun parentalRatingIn(ratings: List<String>): Specification<LibraryItemView> =
        if (ratings.isEmpty()) Specification.unrestricted() else Specification { root, _, _ ->
            root.get<String>("parentalRating").`in`(ratings)
        }

    private fun movieWatchStatus(status: WatchStatusFilter) = Specification<LibraryItemView> { root, _, cb ->
        val watched = root.get<Boolean>("watched")
        val continueWatching = root.get<Boolean>("continueWatching")
        when (status) {
            WatchStatusFilter.UNWATCHED -> cb.and(cb.isFalse(watched), cb.isFalse(continueWatching))
            WatchStatusFilter.IN_PROGRESS -> cb.isTrue(continueWatching)
            WatchStatusFilter.WATCHED -> cb.isTrue(watched)
            WatchStatusFilter.ALL -> cb.conjunction()
        }
    }

    private fun tvShowWatchStatus(status: WatchStatusFilter) = Specification<LibraryItemView> { root, _, cb ->
        val remainingItems = root.get<Long>("remainingItems")
        when (status) {
            WatchStatusFilter.UNWATCHED -> cb.greaterThan(remainingItems, 0L)
            WatchStatusFilter.IN_PROGRESS -> cb.and(
                cb.greaterThan(remainingItems, 0L),
                cb.lessThan(remainingItems, root.get<Long>("totalItems")),
            )
            WatchStatusFilter.WATCHED -> cb.equal(remainingItems, 0L)
            WatchStatusFilter.ALL -> cb.conjunction()
        }
    }
}
