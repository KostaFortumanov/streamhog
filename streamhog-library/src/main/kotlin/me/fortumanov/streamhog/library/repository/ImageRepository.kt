package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Image
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ImageRepository : JpaRepository<Image, Long>
