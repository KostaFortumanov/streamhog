package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.ChapterResponse
import me.fortumanov.streamhog.library.domain.MediaItemChapter
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MediaItemChapterRepository : JpaRepository<MediaItemChapter, Long> {

    @Query(
        """select new me.fortumanov.streamhog.library.domain.ChapterResponse(
            mic.title,
            mic.startMillis
        ) from MediaItemChapter mic
            where mic.mediaItem.id = :mediaItemId
            order by mic.startMillis"""
    )
    fun findByMediaItemId(mediaItemId: Long): List<ChapterResponse>
}
