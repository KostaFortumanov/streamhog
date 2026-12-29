package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.longs.shouldBeInRange
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.playback.ActivePlaybackKey

class NetworkUsageServiceTest : FunSpec({

    val second = 1_000_000_000L

    test("should measure the total and each stream since the last sample") {
        val service = NetworkUsageService { }
        val start = System.nanoTime() + second
        service.sample(0, start)

        service.sent(1_000, ActivePlaybackKey(1, 10))
        service.sent(1_500, ActivePlaybackKey(1, 10))
        service.sent(500, null)
        service.sample(2_000, start + 2 * second)
        service.sample(4_000, start + 4 * second)

        val [_, busy, idle] = service.findUsage().samples
        busy.bitsPerSecond shouldBe 12_000
        busy.streams.map { it.playbackId to it.bitsPerSecond } shouldContainExactly listOf("1-10" to 10_000L)
        idle.bitsPerSecond shouldBe 0
        idle.streams.shouldBeEmpty()
    }

    test("should drop samples older than the history") {
        val service = NetworkUsageService { }
        val start = System.nanoTime() + second
        repeat(200) { service.sample(it * 5_000L, start + it * 5 * second) }

        val usage = service.findUsage()
        val span = usage.samples.last().timeMillis - usage.samples.first().timeMillis
        span shouldBeInRange 0L..usage.historyMillis
        usage.samples.size shouldBe 121
    }
})
