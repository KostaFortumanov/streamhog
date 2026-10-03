package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.playback.SegmentPlan
import me.fortumanov.streamhog.library.service.TranscodingFixtures.transcodingConfiguration

class HlsPlaylistServiceTest : FunSpec({

    val service = HlsPlaylistService(transcodingConfiguration(segmentLengthSeconds = 6.0))

    test("should split into fixed segments with partial last segment") {
        service.fixedSegments(20_000).boundaries shouldBe listOf(0.0, 6.0, 12.0, 18.0, 20.0)
    }

    test("should merge a very short tail into the previous segment") {
        service.fixedSegments(18_500).boundaries shouldBe listOf(0.0, 6.0, 12.0, 18.5)
    }

    test("should cut at first keyframe after segment length") {
        val keyframes = listOf(0.0, 2.1, 4.2, 6.3, 8.4, 10.5, 12.6, 14.7, 16.8, 18.9)
        service.keyframeSegments(keyframes, 20_000).boundaries shouldBe listOf(0.0, 6.3, 12.6, 18.9, 20.0)
    }

    test("should find segment at position") {
        val plan = SegmentPlan(listOf(0.0, 6.0, 12.0, 20.0))
        plan.segmentAt(0.0) shouldBe 0
        plan.segmentAt(6.0) shouldBe 1
        plan.segmentAt(19.9) shouldBe 2
        plan.segmentAt(25.0) shouldBe 2
    }

    test("should write vod playlist") {
        service.playlist(SegmentPlan(listOf(0.0, 6.3, 12.6, 14.0))) shouldBe """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:7
            #EXT-X-MEDIA-SEQUENCE:0
            #EXT-X-PLAYLIST-TYPE:VOD
            #EXTINF:6.300000,
            0.ts
            #EXTINF:6.300000,
            1.ts
            #EXTINF:1.400000,
            2.ts
            #EXT-X-ENDLIST
            
        """.trimIndent()
    }
})
