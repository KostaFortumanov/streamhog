package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.configuration.service.PlaybackConfiguration
import me.fortumanov.streamhog.library.domain.api.PlaybackResponse
import me.fortumanov.streamhog.library.domain.playback.PlaybackState
import me.fortumanov.streamhog.library.event.PlaybackActivityChangedEvent
import me.fortumanov.streamhog.security.domain.StreamhogSession
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.domain.UserRole
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import org.springframework.context.ApplicationEventPublisher
import java.time.Duration
import java.time.Instant

class PlaybackActivityServiceTest : FunSpec({

    val configuration = mock(PlaybackConfiguration::class.java)
    `when`(configuration.progressReportIntervalSeconds).thenReturn(10)
    val playback = mock(PlaybackResponse::class.java)
    `when`(playback.audioStreamId).thenReturn(3)

    fun session(id: Long) = StreamhogSession(
        id = id,
        user = StreamhogUser(id = 1, username = "admin", password = "", role = UserRole.ADMIN),
        token = "token-$id",
        deviceName = "Firefox",
    )

    var events = 0
    lateinit var service: PlaybackActivityService

    beforeEach {
        events = 0
        service = PlaybackActivityService(configuration, ApplicationEventPublisher { if (it == PlaybackActivityChangedEvent) events++ })
    }

    test("should keep the playback decision when progress is reported") {
        service.started(
            session(1),
            mediaItemId = 10,
            positionMillis = 0,
            subtitleStreamId = null,
            playback = playback,
        )
        val startedAt = service.findActive().single().startedAt
        service.progressed(
            session(1),
            mediaItemId = 10,
            positionMillis = 5_000,
            audioStreamId = null,
            subtitleStreamId = 7,
            state = PlaybackState.PAUSED,
        )

        val active = service.findActive().single()
        active.positionMillis shouldBe 5_000
        active.state shouldBe PlaybackState.PAUSED
        active.playback shouldBe playback
        active.audioStreamId shouldBe 3
        active.subtitleStreamId shouldBe 7
        active.startedAt shouldBe startedAt
        events shouldBe 2
    }

    test("should replace the previous item of the same session only") {
        service.started(
            session(1),
            mediaItemId = 10,
            positionMillis = 0,
            subtitleStreamId = null,
            playback = playback,
        )
        service.started(
            session(2),
            mediaItemId = 10,
            positionMillis = 0,
            subtitleStreamId = null,
            playback = playback,
        )
        service.started(
            session(1),
            mediaItemId = 11,
            positionMillis = 0,
            subtitleStreamId = null,
            playback = playback,
        )

        service.findActive().map { it.key.sessionId to it.key.mediaItemId } shouldContainExactly
            listOf(1L to 11L, 2L to 10L)
    }

    test("should remove stopped playbacks") {
        service.started(
            session(1),
            mediaItemId = 10,
            positionMillis = 0,
            subtitleStreamId = null,
            playback = playback,
        )
        service.progressed(
            session(1),
            mediaItemId = 10,
            positionMillis = 5_000,
            audioStreamId = null,
            subtitleStreamId = 7,
            state = PlaybackState.STOPPED,
        )

        service.findActive().shouldBeEmpty()
    }

    test("should drop playing sessions that stop reporting before paused ones") {
        service.progressed(
            session(1),
            mediaItemId = 10,
            positionMillis = 0,
            audioStreamId = null,
            subtitleStreamId = null,
            state = PlaybackState.PLAYING,
        )
        service.progressed(
            session(2),
            mediaItemId = 10,
            positionMillis = 0,
            audioStreamId = null,
            subtitleStreamId = null,
            state = PlaybackState.PAUSED,
        )

        service.removeStale(Instant.now().plus(Duration.ofSeconds(50)))
        service.findActive().size shouldBe 2

        service.removeStale(Instant.now().plus(Duration.ofMinutes(2)))
        service.findActive().map { it.key.sessionId } shouldContainExactly listOf(2L)

        service.removeStale(Instant.now().plus(Duration.ofMinutes(31)))
        service.findActive().shouldBeEmpty()
    }

    test("should only remove the playbacks of a removed session") {
        listOf(session(1), session(2)).forEach {
            service.started(it, mediaItemId = 10, positionMillis = 0, subtitleStreamId = null, playback = playback)
        }

        service.removeSession(1).map { it.key.sessionId } shouldContainExactly listOf(1L)
        service.removeSession(1).shouldBeEmpty()
        service.findActive().map { it.key.sessionId } shouldContainExactly listOf(2L)
        events shouldBe 3
    }
})
