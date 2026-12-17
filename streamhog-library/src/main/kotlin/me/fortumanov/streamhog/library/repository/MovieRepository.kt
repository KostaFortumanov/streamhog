package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Movie
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MovieRepository : JpaRepository<Movie, Long> {

    fun findMovieByMediaItemId(mediaItemId: Long): Movie?

    @Query(
        """select m from Movie m
        join MediaItemLibrary mil on mil.mediaItem = m.mediaItem
        where mil.library.id = :libraryId
    """
    )
    fun findByLibraryId(libraryId: Long): List<Movie>

    @Modifying
    @Query(
        """update Movie m set 
            m.poster = :poster,
            m.backdrop = :backdrop,
            m.thumbnail = :thumbnail,
            m.logo = :logo
        where m.id = :id"""
    )
    fun updateImages(id: Long, poster: Image?, backdrop: Image?, thumbnail: Image?, logo: Image?)
}
