package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.MediaItemLibrary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MediaItemLibraryRepository : JpaRepository<MediaItemLibrary, Long> {

    fun existsByMediaItemIdAndLibraryId(mediaItemId: Long, libraryId: Long): Boolean

    @Query("select mil.library from MediaItemLibrary mil where mil.mediaItem.id = :mediaItemId order by mil.library.sort")
    fun findLibrariesByMediaItemId(mediaItemId: Long): List<Library>

    @Modifying
    @Query("delete from MediaItemLibrary mil where mil.library.id = :libraryId and mil.mediaItem.id in :mediaItemIds")
    fun deleteByLibraryIdAndMediaItemIds(libraryId: Long, mediaItemIds: Collection<Long>): Int

    @Query(
        """select mi.id from MediaItem mi where mi.id in :mediaItemIds
        and not exists (select 1 from MediaItemLibrary mil where mil.mediaItem.id = mi.id)
        """
    )
    fun findMediaItemIdsWithoutLibrary(mediaItemIds: Collection<Long>): List<Long>

    @Query(
        """select mil.mediaItem.id from MediaItemLibrary mil where mil.library.id = :libraryId
        and not exists (
            select 1 from MediaItemLibrary other
            where other.mediaItem.id = mil.mediaItem.id and other.library.id != :libraryId
        )
        """
    )
    fun findMediaItemIdsOnlyInLibrary(libraryId: Long): List<Long>
}
