package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.entity.Library
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface LibraryRepository : JpaRepository<Library, Long>
