package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.playback.AudioConditionContext
import me.fortumanov.streamhog.library.domain.playback.CodecCapability
import me.fortumanov.streamhog.library.domain.playback.VideoConditionContext

class CapabilityConditionEvaluatorTest : FunSpec({

    val evaluator = CapabilityConditionEvaluator()
    val video = VideoConditionContext.of(PlaybackFixtures.h264())
    val audio = AudioConditionContext(codec = "aac", profile = "LC", channels = 6, sampleRate = 48000, bitrate = null)

    test("should evaluate comparisons") {
        evaluator.evaluate("level <= 51", video) shouldBe true
        evaluator.evaluate("level < 41", video) shouldBe false
        evaluator.evaluate("height <= 1080 and bitDepth == 8", video) shouldBe true
        evaluator.evaluate("channels <= 2 or sampleRate > 44100", audio) shouldBe true
    }

    test("should evaluate regex matches") {
        evaluator.evaluate("profile matches 'Main|High'", video) shouldBe true
        evaluator.evaluate("profile matches 'Main|Baseline'", video) shouldBe false
    }

    test("should treat unknown numeric fields as passing") {
        evaluator.evaluate("bitrate <= 1000", audio) shouldBe true
    }

    test("should treat malformed or unknown expressions as false") {
        evaluator.evaluate("level <=", video) shouldBe false
        evaluator.evaluate("unknownField == 1", video) shouldBe false
        evaluator.evaluate("'not a boolean'", video) shouldBe false
    }

    test("should reject type references, constructors and method calls") {
        evaluator.evaluate("T(java.lang.Runtime).getRuntime().exec('touch /tmp/pwned') != null", video) shouldBe false
        evaluator.evaluate("new java.io.File('/tmp').exists()", video) shouldBe false
        evaluator.evaluate("codec.getClass() != null", video) shouldBe false
    }

    test("should reject too long expressions") {
        evaluator.evaluate("level > 0" + " and level > 0".repeat(30), video) shouldBe false
    }

    test("should support codec when any matching capability passes all conditions") {
        val capabilities = listOf(
            CodecCapability("hevc"),
            CodecCapability("h264", listOf("level <= 31")),
            CodecCapability("H264", listOf("level <= 51", "profile matches 'High|Main'")),
        )
        evaluator.isSupported(capabilities, video) shouldBe true
        evaluator.isSupported(capabilities.take(2), video) shouldBe false
        evaluator.isSupported(emptyList(), video) shouldBe false
    }
})
