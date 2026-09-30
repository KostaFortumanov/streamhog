package me.fortumanov.streamhog.library.transcode

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.playback.TranscodeProgress

class ProgressParserTest : FunSpec({

    fun block(progress: String, speed: String) = """
        frame=1008
        fps=48.20
        stream_0_0_q=-1.0
        bitrate=N/A
        out_time_us=41994667
        out_time=00:00:41.994667
        speed=$speed
        progress=$progress
    """.trimIndent().lines()

    test("should emit progress on progress line") {
        val parser = ProgressParser()
        val results = block("continue", "51.5x").map(parser::parse)

        results.dropLast(1).forEach { it.shouldBeNull() }
        results.last() shouldBe TranscodeProgress(
            frame = 1008,
            fps = 48.2,
            outTimeMillis = 41994,
            speed = 51.5,
            finished = false,
        )
    }

    test("should handle unavailable values and end") {
        val parser = ProgressParser()
        val result = (listOf("out_time_us=N/A") + block("end", "N/A").drop(5)).mapNotNull(parser::parse).single()

        result.outTimeMillis.shouldBeNull()
        result.speed.shouldBeNull()
        result.finished shouldBe true
    }

    test("should ignore lines without values") {
        ProgressParser().parse("garbage").shouldBeNull()
    }
})
