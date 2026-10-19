package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaStreamType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MediaItemStreamRepository : JpaRepository<MediaItemStream, Long> {

    @Query(
        """select mis 
        from MediaItemStream mis 
        where mis.mediaItem.id = :mediaItemId 
        order by mis.external desc, mis.index
        """
    )
    fun findByMediaItemId(mediaItemId: Long): List<MediaItemStream>

    fun findAllByMediaItemIdOrderByIndex(mediaItemIds: Long): List<MediaItemStream>

    fun findAllByMediaItemAndTypeAndExternalIsTrue(mediaItem: MediaItem, type: MediaStreamType): List<MediaItemStream>

    fun findByIdAndType(id: Long, type: MediaStreamType): MediaItemStream?

    @Query(
        """select mis
        from MediaItemStream mis
        join fetch mis.mediaItem mi
        join fetch mi.library l
        left join fetch l.image
        where mis.type = :type and mis.external = false
        """
    )
    fun findAllByTypeAndExternalIsFalse(type: MediaStreamType): List<MediaItemStream>
}
