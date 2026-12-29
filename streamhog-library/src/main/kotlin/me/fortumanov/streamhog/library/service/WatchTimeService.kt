package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.WatchTime
import me.fortumanov.streamhog.library.event.MediaWatchedEvent
import me.fortumanov.streamhog.library.repository.MediaItemRepository
import me.fortumanov.streamhog.library.repository.WatchTimeRepository
import me.fortumanov.streamhog.security.repository.StreamhogUserRepository
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

@Service
class WatchTimeService(
    private val watchTimeRepository: WatchTimeRepository,
    private val mediaItemRepository: MediaItemRepository,
    private val userRepository: StreamhogUserRepository,
) {

    // the same user can watch the same thing on two devices, which must not add the row of a day twice
    private val lock = ReentrantLock()

    @EventListener
    fun record(event: MediaWatchedEvent) = lock.withLock {
        val today = LocalDate.now()
        if (watchTimeRepository.add(event.userId, event.mediaItemId, today, event.watchedMillis) == 0) {
            watchTimeRepository.save(
                WatchTime(
                    id = 0L,
                    user = userRepository.getReferenceById(event.userId),
                    mediaItem = mediaItemRepository.getReferenceById(event.mediaItemId),
                    watchedOn = today,
                    watchedMillis = event.watchedMillis,
                )
            )
        }
    }
}
