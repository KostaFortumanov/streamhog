package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MediaItemChapter
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface MediaItemChapterRepository : JpaRepository<MediaItemChapter, Long>
