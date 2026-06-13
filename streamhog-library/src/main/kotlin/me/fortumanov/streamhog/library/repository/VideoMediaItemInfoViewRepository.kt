package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.VideoMediaItemInfoView
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface VideoMediaItemInfoViewRepository : JpaRepository<VideoMediaItemInfoView, Long>
