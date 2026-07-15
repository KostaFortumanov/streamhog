package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemStream
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.api.StreamResponse
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MediaItemStreamRepository : JpaRepository<MediaItemStream, Long> {

    @Query(
        """select new me.fortumanov.streamhog.library.domain.api.StreamResponse(
            mis.index,
            mis.title,
            mis.language,
            mis.default,
            mis.forced,
            mis.hearingImpaired,
            mis.type
        ) from MediaItemStream mis
            where mis.mediaItem.id = :mediaItemId
            order by mis.index"""
    )
    fun findByMediaItemId(mediaItemId: Long): List<StreamResponse>

    fun findAllByMediaItemIdOrderByIndex(mediaItemIds: Long): List<MediaItemStream>

    fun findAllByMediaItemAndTypeAndExternalIsTrue(mediaItem: MediaItem, type: MediaStreamType): List<MediaItemStream>
}
