package me.fortumanov.streamhog.library.service

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.playback.PlaybackDecision
import me.fortumanov.streamhog.library.domain.playback.PlaybackMethod
import me.fortumanov.streamhog.library.domain.playback.SegmentPlan
import me.fortumanov.streamhog.library.domain.playback.StreamAction
import me.fortumanov.streamhog.library.service.PlaybackFixtures.h264
import me.fortumanov.streamhog.library.service.PlaybackFixtures.mediaItem
import me.fortumanov.streamhog.library.service.PlaybackFixtures.stream
import me.fortumanov.streamhog.library.service.TranscodingFixtures.audioConfiguration
import me.fortumanov.streamhog.library.service.TranscodingFixtures.transcodingConfiguration
import me.fortumanov.streamhog.library.service.TranscodingFixtures.videoConfiguration
import me.fortumanov.streamhog.library.transcode.SegmentRequestSupersededException
import me.fortumanov.streamhog.library.transcode.TranscodeSessionClosedException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList

class TranscodeSessionServiceTest : FunSpec({

    val configuration = transcodingConfiguration(
        directory = Files.createTempDirectory("transcode-test"),
        segmentTimeout = Duration.ofSeconds(3),
    )
    val startedSegments = CopyOnWriteArrayList<Int>()
    val commandBuilder = object : FfMpegCommandBuilder(configuration, videoConfiguration(), audioConfiguration()) {
        override fun build(
            decision: PlaybackDecision,
            plan: SegmentPlan,
            startSegment: Int,
            outputDirectory: Path,
            keyframes: List<Double>?,
        ): List<String> = listOf("sleep", "60").also { startedSegments += startSegment }
    }
    val service = TranscodeSessionService(
        configuration,
        KeyframeService(configuration),
        HlsPlaylistService(configuration),
        commandBuilder,
    )

    val mediaItem = mediaItem(durationMillis = 3_600_000)
    val decision = PlaybackDecision(
        method = PlaybackMethod.TRANSCODE,
        mediaItem = mediaItem,
        videoStream = h264(mediaItem),
        audioStream = stream(20, 1, MediaStreamType.AUDIO, "aac", mediaItem),
        burnInSubtitleStream = null,
        videoAction = StreamAction.TRANSCODE,
        audioAction = StreamAction.COPY,
        reasons = emptySet(),
    )

    beforeEach { startedSegments.clear() }
    afterEach { service.stopAll() }

    test("should not start jobs for a removed session") {
        val session = service.create(decision, userId = 1, startPositionMillis = 0)
        val job = session.job!!
        service.remove(session.id)

        shouldThrow<TranscodeSessionClosedException> { service.segment(session, 100) }
        session.job.shouldBeNull()
        job.running shouldBe false
        startedSegments shouldContainExactly listOf(0)
    }

    test("should not let a superseded request restart the transcode") {
        val session = service.create(decision, userId = 1, startPositionMillis = 0)

        val stale = CompletableFuture.supplyAsync { runCatching { service.segment(session, 100) } }
        Thread.sleep(300)
        val latest = CompletableFuture.supplyAsync { runCatching { service.segment(session, 200) } }

        stale.get().exceptionOrNull()!!::class shouldBe SegmentRequestSupersededException::class
        latest.get()
        startedSegments shouldContainExactly listOf(0, 100, 200)
        session.job!!.startSegment shouldBe 200
    }
})
