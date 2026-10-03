package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.domain.HardwareAcceleration
import me.fortumanov.streamhog.configuration.domain.SoftwarePreset
import me.fortumanov.streamhog.configuration.domain.ToneMappingMode
import me.fortumanov.streamhog.configuration.service.TranscodingAudioConfiguration
import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.configuration.service.TranscodingVideoConfiguration
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.nio.file.Path
import java.time.Duration

object TranscodingFixtures {

    fun transcodingConfiguration(
        directory: Path = Path.of("./data/transcode"),
        cacheDirectory: Path = Path.of("./data/cache"),
        segmentLengthSeconds: Double = 6.0,
        segmentTimeout: Duration = Duration.ofSeconds(60),
        copyVideoCodecs: Set<String> = setOf("h264"),
        copyAudioCodecs: Set<String> = setOf("aac", "mp3"),
    ): TranscodingConfiguration = mock<TranscodingConfiguration>().also {
        `when`(it.directory).thenReturn(directory)
        `when`(it.cacheDirectory).thenReturn(cacheDirectory)
        `when`(it.ffmpegPath).thenReturn("ffmpeg")
        `when`(it.ffprobePath).thenReturn("ffprobe")
        `when`(it.segmentLengthSeconds).thenReturn(segmentLengthSeconds)
        `when`(it.idleTimeout).thenReturn(Duration.ofMinutes(5))
        `when`(it.restartThreshold).thenReturn(Duration.ofSeconds(10))
        `when`(it.segmentTimeout).thenReturn(segmentTimeout)
        `when`(it.keyframeTimeout).thenReturn(Duration.ofSeconds(120))
        `when`(it.maxConcurrentJobs).thenReturn(2)
        `when`(it.copyVideoCodecs).thenReturn(copyVideoCodecs)
        `when`(it.copyAudioCodecs).thenReturn(copyAudioCodecs)
    }

    fun videoConfiguration(
        hardwareAcceleration: HardwareAcceleration = HardwareAcceleration.NONE,
        quality: Int = 23,
        softwarePreset: SoftwarePreset = SoftwarePreset.VERYFAST,
        extraEncoderArgs: List<String> = emptyList(),
        toneMappingMode: ToneMappingMode = ToneMappingMode.NONE,
    ): TranscodingVideoConfiguration = mock<TranscodingVideoConfiguration>().also {
        `when`(it.hardwareAcceleration).thenReturn(hardwareAcceleration)
        `when`(it.vaapiDevice).thenReturn("/dev/dri/renderD128")
        `when`(it.hardwareDecodeCodecs).thenReturn(setOf("h264", "hevc", "vp9", "av1", "mpeg2video"))
        `when`(it.quality).thenReturn(quality)
        `when`(it.softwarePreset).thenReturn(softwarePreset)
        `when`(it.extraEncoderArgs).thenReturn(extraEncoderArgs)
        `when`(it.maxHeight).thenReturn(1080)
        `when`(it.toneMappingMode).thenReturn(toneMappingMode)
        `when`(it.toneMappingAlgorithm).thenReturn("bt.2390")
    }

    fun audioConfiguration(): TranscodingAudioConfiguration = mock<TranscodingAudioConfiguration>().also {
        `when`(it.encoder).thenReturn("aac")
        `when`(it.bitrate).thenReturn("192k")
        `when`(it.maxChannels).thenReturn(2)
    }

    fun commandBuilder(
        video: TranscodingVideoConfiguration = videoConfiguration(),
    ) = FfMpegCommandBuilder(transcodingConfiguration(), video, audioConfiguration())
}
