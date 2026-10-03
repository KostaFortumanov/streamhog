package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.service.TranscodingFixtures.transcodingConfiguration
import org.mockito.Mockito.mock
import tools.jackson.databind.ObjectMapper

class FfProbeServiceTest : FunSpec({

    val processRunnerMock = mock<ProcessRunner>()
    val service = FfProbeService(processRunnerMock, ObjectMapper(), transcodingConfiguration(), mock())

    test("should simplify aspect ratio") {
        val result = service.simplifyAspectRatio("1920:1080")
        result shouldBe "16:9"
    }
})
