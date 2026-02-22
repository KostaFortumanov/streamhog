package me.fortumanov.streamhog.repository

import me.fortumanov.streamhog.enitity.Library
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface LibraryRepository : JpaRepository<Library, Long>
