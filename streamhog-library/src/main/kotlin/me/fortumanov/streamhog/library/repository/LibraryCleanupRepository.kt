package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.Library
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface LibraryCleanupRepository : JpaRepository<Library, Long> {

    @Query("select distinct e.season.tvShow.id from Episode e where e.mediaItem.library.id = :libraryId")
    fun findTvShowIds(libraryId: Long): List<Long>

    @Query(
        """select i.id from Image i
        where exists (
            select 1 from Movie m where m.mediaItem.library.id = :libraryId
            and i.id in (m.poster.id, m.backdrop.id, m.thumbnail.id, m.logo.id)
        )
        or exists (select 1 from Episode e where e.mediaItem.library.id = :libraryId and e.image.id = i.id)
    """
    )
    fun findMediaImageIds(libraryId: Long): List<Long>

    @Query(
        """select t.id from TvShow t where t.id in :tvShowIds and not exists (
            select 1 from Episode e where e.season.tvShow.id = t.id and e.mediaItem is not null
        )
    """
    )
    fun findTvShowIdsWithoutMedia(tvShowIds: Collection<Long>): List<Long>

    @Query(
        """select i.id from Image i
        where exists (
            select 1 from TvShow t where t.id in :tvShowIds
            and i.id in (t.poster.id, t.backdrop.id, t.thumbnail.id, t.logo.id)
        )
        or exists (select 1 from Season s where s.tvShow.id in :tvShowIds and s.image.id = i.id)
        or exists (select 1 from Episode e where e.season.tvShow.id in :tvShowIds and e.image.id = i.id)
    """
    )
    fun findTvShowImageIds(tvShowIds: Collection<Long>): List<Long>

    @Modifying
    @Query("delete from TvShow t where t.id in :tvShowIds")
    fun deleteTvShows(tvShowIds: Collection<Long>): Int

    @Modifying
    @Query("delete from Library l where l.id = :libraryId")
    fun deleteLibrary(libraryId: Long): Int

    @Query("select i.path from Image i where i.id in :imageIds")
    fun findImagePaths(imageIds: Collection<Long>): List<String>

    @Modifying
    @Query("delete from Image i where i.id in :imageIds")
    fun deleteImages(imageIds: Collection<Long>): Int
}
