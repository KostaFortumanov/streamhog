package me.fortumanov.streamhog.library.domain.playback

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class ActivePlaybackTest : FunSpec({

    val reportedAt = Instant.parse("2026-12-25T20:00:00Z")
    val now = reportedAt.plusSeconds(10)

    fun playback(state: PlaybackState) = ActivePlayback(
        key = ActivePlaybackKey(1, 10),
        username = "admin",
        deviceName = "Firefox",
        state = state,
        positionMillis = 60_000,
        audioStreamId = null,
        subtitleStreamId = null,
        playback = null,
        startedAt = reportedAt,
        updatedAt = reportedAt,
    )

    test("should count what was played since the last report") {
        playback(PlaybackState.PLAYING).watchedMillis(69_500, now) shouldBe 9_500
    }

    test("should not count skipped parts") {
        playback(PlaybackState.PLAYING).watchedMillis(600_000, now) shouldBe 10_000
        playback(PlaybackState.PLAYING).watchedMillis(5_000, now) shouldBe 0
    }

    test("should not count paused or buffering players") {
        playback(PlaybackState.PAUSED).watchedMillis(69_500, now) shouldBe 0
        playback(PlaybackState.PLAYING).watchedMillis(60_000, now) shouldBe 0
    }
})
