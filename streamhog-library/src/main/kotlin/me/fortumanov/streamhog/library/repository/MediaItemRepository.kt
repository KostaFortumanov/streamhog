package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemPath
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MediaItemRepository : JpaRepository<MediaItem, Long> {

    @Query("select mi.path from MediaItem mi where mi.id = :id")
    fun findPathById(id: Long): String?

    fun findByPath(path: String): MediaItem?

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemPath(mil.mediaItem.id, mil.mediaItem.path)
        from MediaItemLibrary mil where mil.library.id = :libraryId
        """
    )
    fun findPathsByLibraryId(libraryId: Long): List<MediaItemPath>

    @Query("select coalesce(sum(mi.durationMillis), 0L) from MediaItem mi")
    fun sumDurationMillis(): Long
}
