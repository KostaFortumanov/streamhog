package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.ActionTarget
import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.repository.UserLibraryAccessRepository
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.stereotype.Service

@Service
class LibraryAccessService(private val repository: UserLibraryAccessRepository) {

    fun canAccessLibrary(user: StreamhogUser, libraryId: Long): Boolean =
        user.canAccessAllLibraries || repository.existsByUserIdAndLibraryId(user.id, libraryId)

    fun accessibleImage(user: StreamhogUser, library: Library): Image? = library.image?.takeIf {
        library.customImage || user.canAccessAllMedia || repository.canAccessBackdrop(user.id, it.id)
    }

    fun canAccessMediaItem(user: StreamhogUser, mediaItemId: Long): Boolean =
        user.canAccessAllMedia || repository.canAccessMediaItem(user.id, mediaItemId)

    fun canAccessSeason(user: StreamhogUser, seasonId: Long): Boolean =
        user.canAccessAllMedia || repository.canAccessSeason(user.id, seasonId)

    fun canAccessTvShow(user: StreamhogUser, tvShowId: Long): Boolean =
        user.canAccessAllMedia || repository.canAccessTvShow(user.id, tvShowId)

    fun canAccess(user: StreamhogUser, target: ActionTarget, id: Long): Boolean = when (target) {
        ActionTarget.LIBRARY -> canAccessLibrary(user, id)
        ActionTarget.TV_SHOW -> canAccessTvShow(user, id)
        ActionTarget.SEASON -> canAccessSeason(user, id)
        ActionTarget.MEDIA_ITEM -> canAccessMediaItem(user, id)
    }
}
