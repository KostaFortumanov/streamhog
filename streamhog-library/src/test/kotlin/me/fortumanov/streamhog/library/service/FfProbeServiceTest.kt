package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.ProcessResult
import me.fortumanov.streamhog.library.service.TranscodingFixtures.transcodingConfiguration
import org.mockito.ArgumentMatchers.anyList
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import tools.jackson.module.kotlin.jacksonObjectMapper
import kotlin.io.path.Path

class FfProbeServiceTest : FunSpec({

    val processRunnerMock = mock<ProcessRunner>()
    val service = FfProbeService(processRunnerMock, jacksonObjectMapper(), transcodingConfiguration(), mock())

    test("should simplify aspect ratio") {
        val result = service.simplifyAspectRatio("1920:1080")
        result shouldBe "16:9"
    }

    test("should map container by file extension") {
        service.mapContainer("matroska,webm", Path("movie.mkv")) shouldBe "matroska"
        service.mapContainer("matroska,webm", Path("movie.webm")) shouldBe "webm"
        service.mapContainer("mov,mp4,m4a,3gp,3g2,mj2", Path("movie.m4v")) shouldBe "mp4"
    }

    test("should keep container when extension does not match") {
        service.mapContainer("matroska,webm", Path("movie.mp4")) shouldBe "matroska,webm"
        service.mapContainer("matroska,webm", Path("movie.bin")) shouldBe "matroska,webm"
    }

    test("should fall back to stream duration and file size") {
        val file = tempfile(suffix = ".mkv").apply { writeBytes(ByteArray(1234)) }
        `when`(processRunnerMock.run(anyList())).thenReturn(
            ProcessResult(
                stdout = """
                    {
                      "streams": [
                        { "index": 0, "codec_type": "video", "codec_name": "h264", "codec_tag": "0x0000", "codec_tag_string": "[0][0][0][0]", "duration": "10.500" },
                        { "index": 1, "codec_type": "audio", "codec_name": "aac", "codec_tag": "0x0000", "codec_tag_string": "[0][0][0][0]", "duration": "12.250" }
                      ],
                      "format": { "format_name": "matroska,webm" }
                    }
                """.trimIndent(),
                stderr = "",
                exitCode = 0,
            )
        )

        val result = service.probeFile(file.toPath())

        result?.durationMillis shouldBe 12250L
        result?.sizeBytes shouldBe 1234L
        result?.container shouldBe "matroska"
    }
})
