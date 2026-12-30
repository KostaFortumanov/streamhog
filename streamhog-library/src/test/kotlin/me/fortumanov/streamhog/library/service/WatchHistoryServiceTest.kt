package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.configuration.service.PlaybackConfiguration
import me.fortumanov.streamhog.library.domain.WatchHistory
import me.fortumanov.streamhog.library.repository.WatchHistoryRepository
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.domain.UserRole
import org.mockito.Mockito.*
import java.time.Duration

class WatchHistoryServiceTest : FunSpec({

    val user = StreamhogUser(id = 1, username = "admin", password = "", role = UserRole.ADMIN)

    fun play(durationMillis: Long, positionMillis: Long): WatchHistory {
        val configuration = mock<PlaybackConfiguration>()
        `when`(configuration.shortVideoThreshold).thenReturn(Duration.ofMinutes(5))
        `when`(configuration.minWatched).thenReturn(Duration.ofSeconds(30))
        `when`(configuration.watchThresholdFraction).thenReturn(0.05)

        val saved = mutableListOf<WatchHistory>()
        val repository = mock<WatchHistoryRepository>()
        `when`(repository.save(any(WatchHistory::class.java))).thenAnswer { invocation ->
            invocation.getArgument<WatchHistory>(0).also(saved::add)
        }

        val mediaItem = PlaybackFixtures.mediaItem().copy(durationMillis = durationMillis)
        WatchHistoryService(mock(), mock(), repository, mock(), configuration, mock())
            .updateWatchProgress(mediaItem, user, positionMillis, audioId = null, subtitleId = null)
        return saved.single()
    }

    test("video shorter than the minimum is watched near its end") {
        play(durationMillis = 18_920, positionMillis = 17_000).watched shouldBe false

        val history = play(durationMillis = 18_920, positionMillis = 18_920)
        history.watched shouldBe true
        history.playCount shouldBe 1
        history.continueWatching shouldBe false
    }

    test("short video is watched after the minimum") {
        play(durationMillis = 240_000, positionMillis = 29_999).watched shouldBe false
        play(durationMillis = 240_000, positionMillis = 30_000).watched shouldBe true
    }

    test("long video is watched near its end") {
        play(durationMillis = 6_000_000, positionMillis = 5_699_999).watched shouldBe false
        play(durationMillis = 6_000_000, positionMillis = 5_700_000).watched shouldBe true
    }

    test("video without a duration is not watched at the start") {
        play(durationMillis = 0, positionMillis = 0).watched shouldBe false
    }
})
