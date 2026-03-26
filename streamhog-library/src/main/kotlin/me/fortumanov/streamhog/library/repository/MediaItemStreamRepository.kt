package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.MediaItemStream
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface MediaItemStreamRepository : JpaRepository<MediaItemStream, Long>
