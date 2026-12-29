package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.*
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface LibraryRepository : JpaRepository<Library, Long> {

    @Query("select l from Library l left join fetch l.image order by l.sort")
    override fun findAll(): List<Library>

    fun findBySlug(slug: String): Library?

    @Query(
        """select v from LibraryItemView v
        where v.libraryType = :type and v.id in :ids and v.userId = :userId 
        order by v.releaseDate
    """
    )
    fun findLibraryItemsByTypeAndIdsOrderByReleaseDate(
        type: LibraryType,
        ids: Collection<Long>,
        userId: Long,
    ): List<LibraryItemView>

    @Query(
        """select v from LibraryItemView v
        where v.userId = :userId and v.libraryId = :libraryId
        and not v.watched
        order by v.dateAdded desc
        limit 16
    """
    )
    fun findRecentlyAdded(libraryId: Long, userId: Long): List<LibraryItemView>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.LibraryItemKey(v.libraryType, v.id)
        from LibraryItemView v
        where v.userId = :userId and not v.watched
        group by v.libraryType, v.id
        order by max(v.dateAdded) desc, v.libraryType, v.id
        limit 16
    """
    )
    fun findFeaturedItemKeys(userId: Long): List<LibraryItemKey>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.LibraryStorage(
            l.id,
            l.title,
            count(mi.id),
            coalesce(sum(mi.sizeBytes), 0L)
        ) from Library l
            left join MediaItemLibrary mil on mil.library = l
            left join mil.mediaItem mi
            group by l.id, l.title, l.sort
            order by l.sort
        """
    )
    fun findStorage(): List<LibraryStorage>

    @Query("select v from LibraryItemView v where v.userId = :userId and v.id in :ids")
    fun findLibraryItemsByIds(userId: Long, ids: Collection<Long>): List<LibraryItemView>

    @Modifying
    @Transactional
    @Query("update Library l set l.image = :image, l.dateLastRefreshed = current_timestamp where l.id =:id")
    fun updateThumbnailAndDateRefreshed(image: Image?, id: Long): Int

    @Modifying
    @Transactional
    @Query("update Library l set l.sort = :sort where l.id = :id")
    fun updateSort(id: Long, sort: Int): Int

    @Modifying
    @Transactional
    @Query("update Library l set l.image = :image, l.customImage = :customImage where l.id = :id")
    fun updateImage(id: Long, image: Image?, customImage: Boolean): Int

    @Modifying
    @Transactional
    @Query("update Library l set l.image = :replacement where l.image = :replaced")
    fun replaceImage(replaced: Image, replacement: Image): Int

    @Query(
        """select count(*) from Movie m
        join Image i on m.backdrop.id = i.id
        join MediaItemLibrary mil on mil.mediaItem = m.mediaItem
        where mil.library.id = :libraryId
    """
    )
    fun countMovieBackdropImagesForLibrary(libraryId: Long): Int

    @Query(
        """select m.backdrop from Movie m
        join MediaItemLibrary mil on mil.mediaItem = m.mediaItem
        where mil.library.id = :libraryId
    """
    )
    fun findMovieBackdropsForLibrary(libraryId: Long, pageable: Pageable): List<Image>

    @Query(
        """select count(*) from Episode e
        join Image i on e.season.tvShow.backdrop.id = i.id
        join MediaItemLibrary mil on mil.mediaItem = e.mediaItem
        where mil.library.id = :libraryId
    """
    )
    fun countTvShowBackdropImagesForLibrary(libraryId: Long): Int

    @Query(
        """select e.season.tvShow.backdrop from Episode e
        join MediaItemLibrary mil on mil.mediaItem = e.mediaItem
        where mil.library.id = :libraryId
    """
    )
    fun findTvShowBackdropsForLibrary(libraryId: Long, pageable: Pageable): List<Image>
}
