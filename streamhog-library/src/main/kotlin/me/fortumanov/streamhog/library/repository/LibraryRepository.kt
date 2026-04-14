package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Library
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface LibraryRepository : JpaRepository<Library, Long> {

    @Modifying
    @Transactional
    @Query("update Library l set l.image = :image, l.dateLastRefreshed = current_timestamp where l.id =:id")
    fun updateThumbnailAndDateRefreshed(image: Image?, id: Long): Int

    @Query(
        """select count(*) from Movie m
        join Image i on m.backdrop.id = i.id 
        where m.mediaItem.library.id = :libraryId
    """
    )
    fun countMovieBackdropImagesForLibrary(libraryId: Long): Int

    @Query("select m.backdrop from Movie m where m.mediaItem.library.id = :libraryId")
    fun findMovieBackdropsForLibrary(libraryId: Long, pageable: Pageable): List<Image>

    @Query(
        """select count(*) from Episode e
        join Image i on e.season.tvShow.backdrop.id = i.id 
        where e.mediaItem.library.id = :libraryId
    """
    )
    fun countTvShowBackdropImagesForLibrary(libraryId: Long): Int

    @Query("select e.season.tvShow.backdrop from Episode e where e.mediaItem.library.id = :libraryId")
    fun findTvShowBackdropsForLibrary(libraryId: Long, pageable: Pageable): List<Image>
}
