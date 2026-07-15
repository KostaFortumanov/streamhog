package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MediaItem
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MediaItemRepository : JpaRepository<MediaItem, Long> {

    @Query("select mi.path from MediaItem mi where mi.id = :id")
    fun findPathById(id: Long): String?

    fun findByPathAndLibraryId(path: String, libraryId: Long): MediaItem?
}
