package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.UserLibraryAccessView
import me.fortumanov.streamhog.library.domain.UserLibraryAccessViewId
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface UserLibraryAccessRepository : JpaRepository<UserLibraryAccessView, UserLibraryAccessViewId> {

    @Query("select a.libraryId from UserLibraryAccessView a where a.userId = :userId")
    fun findLibraryIds(userId: Long): Set<Long>

    fun existsByUserIdAndLibraryId(userId: Long, libraryId: Long): Boolean

    @Query(
        """select count(*) > 0 from UserMediaAccessView a
        where a.userId = :userId and a.mediaItemId = :mediaItemId
    """
    )
    fun canAccessMediaItem(userId: Long, mediaItemId: Long): Boolean

    @Query(
        """select count(e) > 0 from Episode e
        join UserMediaAccessView a on a.mediaItemId = e.mediaItem.id
        where a.userId = :userId and e.season.id = :seasonId
    """
    )
    fun canAccessSeason(userId: Long, seasonId: Long): Boolean

    @Query(
        """select count(e) > 0 from Episode e
        join UserMediaAccessView a on a.mediaItemId = e.mediaItem.id
        where a.userId = :userId and e.season.tvShow.id = :tvShowId
    """
    )
    fun canAccessTvShow(userId: Long, tvShowId: Long): Boolean

    @Query(
        """select count(*) > 0 from UserMediaAccessView a
        where a.userId = :userId and (
            a.mediaItemId in (select m.mediaItem.id from Movie m where m.backdrop.id = :imageId)
            or a.mediaItemId in (select e.mediaItem.id from Episode e where e.season.tvShow.backdrop.id = :imageId)
        )
    """
    )
    fun canAccessBackdrop(userId: Long, imageId: Long): Boolean
}
