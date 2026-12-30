package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.LibraryItemView
import me.fortumanov.streamhog.library.domain.LibraryItemViewId
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
interface LibraryItemViewRepository : JpaRepository<LibraryItemView, LibraryItemViewId>,
    JpaSpecificationExecutor<LibraryItemView> {

    @Query(
        """select distinct mg.genre.name from MovieGenre mg, LibraryItemView v
        where v.id = mg.movie.id and v.libraryType = me.fortumanov.streamhog.library.domain.LibraryType.MOVIES
        and v.libraryId = :libraryId and v.userId = :userId
        order by mg.genre.name
    """
    )
    fun findMovieGenres(libraryId: Long, userId: Long): List<String>

    @Query(
        """select distinct tg.genre.name from TvShowGenre tg, LibraryItemView v
        where v.id = tg.tvShow.id and v.libraryType = me.fortumanov.streamhog.library.domain.LibraryType.TV_SHOWS
        and v.libraryId = :libraryId and v.userId = :userId
        order by tg.genre.name
    """
    )
    fun findTvShowGenres(libraryId: Long, userId: Long): List<String>

    @Query(
        """select distinct v.parentalRating from LibraryItemView v
        where v.libraryId = :libraryId and v.userId = :userId and v.parentalRating is not null
        order by v.parentalRating
    """
    )
    fun findParentalRatings(libraryId: Long, userId: Long): List<String>

    @Query("select min(v.releaseDate) from LibraryItemView v where v.libraryId = :libraryId and v.userId = :userId")
    fun findMinReleaseDate(libraryId: Long, userId: Long): LocalDate?

    @Query("select max(v.releaseDate) from LibraryItemView v where v.libraryId = :libraryId and v.userId = :userId")
    fun findMaxReleaseDate(libraryId: Long, userId: Long): LocalDate?
}
