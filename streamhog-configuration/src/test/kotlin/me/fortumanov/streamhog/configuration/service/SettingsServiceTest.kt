package me.fortumanov.streamhog.configuration.service

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import me.fortumanov.streamhog.configuration.domain.UserConfigKeys
import org.mockito.Mockito.*

class SettingsServiceTest : FunSpec({

    val store = mock<ConfigurationStore>()
    val service = SettingsService(store)

    beforeTest { reset(store) }

    test("should normalize values and reset defaults") {
        service.saveServerSettings(
            mapOf(
                ConfigKeys.Transcoding.MAX_CONCURRENT_JOBS.key to " 4 ",
                ConfigKeys.Transcoding.SEGMENT_LENGTH_SECONDS.key to "6",
                ConfigKeys.Transcoding.COPY_VIDEO_CODECS.key to """[ "h264", "hevc" ]""",
                ConfigKeys.TranscodingVideo.HARDWARE_ACCELERATION.key to "VAAPI",
                ConfigKeys.Library.FFPROBE_PROBE_SIZE.key to null,
            )
        )

        verify(store).save(
            mapOf(
                ConfigKeys.Transcoding.MAX_CONCURRENT_JOBS.key to "4",
                ConfigKeys.Transcoding.SEGMENT_LENGTH_SECONDS.key to null,
                ConfigKeys.Transcoding.COPY_VIDEO_CODECS.key to """["h264","hevc"]""",
                ConfigKeys.TranscodingVideo.HARDWARE_ACCELERATION.key to "VAAPI",
                ConfigKeys.Library.FFPROBE_PROBE_SIZE.key to null,
            )
        )
    }

    test("should keep masked passwords") {
        service.saveServerSettings(
            mapOf(
                ConfigKeys.Metadata.TMDB_READ_ACCESS_TOKEN.key to SettingsService.MASK,
                ConfigKeys.Metadata.OMDB_API_KEY.key to "new-key",
            )
        )

        verify(store).save(mapOf(ConfigKeys.Metadata.OMDB_API_KEY.key to "new-key"))
    }

    test("should reject invalid values and unknown keys") {
        listOf(
            ConfigKeys.Transcoding.MAX_CONCURRENT_JOBS.key to "two",
            ConfigKeys.TranscodingVideo.HARDWARE_ACCELERATION.key to "CUDA",
            ConfigKeys.Transcoding.IDLE_TIMEOUT_MINUTES.key to "5m",
            ConfigKeys.Transcoding.IDLE_TIMEOUT_MINUTES.key to "0",
            ConfigKeys.Transcoding.SEGMENT_TIMEOUT_SECONDS.key to "-5",
            ConfigKeys.Transcoding.COPY_AUDIO_CODECS.key to "aac",
            ConfigKeys.Security.SECURE_AUTH_COOKIE.key to "yes",
            "unknown.key" to "value",
        ).forEach { [key, input] ->
            shouldThrow<IllegalArgumentException> { service.saveServerSettings(mapOf(key to input)) }
        }
        shouldThrow<IllegalArgumentException> {
            service.saveUserSettings(1, mapOf(ConfigKeys.Transcoding.DIRECTORY.key to "/tmp"))
        }
    }

    test("should mask passwords and mark overridden values") {
        `when`(store.values()).thenReturn(
            mapOf(
                ConfigKeys.Metadata.TMDB_READ_ACCESS_TOKEN.key to "secret",
                ConfigKeys.Transcoding.MAX_CONCURRENT_JOBS.key to "4",
            )
        )

        val settings = service.findServerSettings().flatMap { it.settings }.associateBy { it.key }

        settings.getValue(ConfigKeys.Metadata.TMDB_READ_ACCESS_TOKEN.key).value shouldBe SettingsService.MASK
        settings.getValue(ConfigKeys.Metadata.OMDB_API_KEY.key).value shouldBe ""
        settings.getValue(ConfigKeys.Transcoding.MAX_CONCURRENT_JOBS.key).value shouldBe "4"
        settings.getValue(ConfigKeys.Transcoding.MAX_CONCURRENT_JOBS.key).isDefault shouldBe false
        settings.getValue(ConfigKeys.Transcoding.DIRECTORY.key).isDefault shouldBe true
    }

    test("should save user colors lowercase") {
        service.saveUserSettings(1, mapOf(UserConfigKeys.Subtitles.TEXT_COLOR.key to "#FFFF00"))

        verify(store).saveUser(1, mapOf(UserConfigKeys.Subtitles.TEXT_COLOR.key to "#ffff00"))
    }

    test("should only accept a full provider order") {
        service.saveServerSettings(mapOf(ConfigKeys.Metadata.PROVIDER_ORDER.key to """["OMDB", "TMDB"]"""))
        verify(store).save(mapOf(ConfigKeys.Metadata.PROVIDER_ORDER.key to """["OMDB","TMDB"]"""))

        listOf("""["TMDB"]""", """["TMDB","TMDB"]""", """["TMDB","OMDB","OTHER"]""").forEach {
            shouldThrow<IllegalArgumentException> {
                service.saveServerSettings(mapOf(ConfigKeys.Metadata.PROVIDER_ORDER.key to it))
            }
        }
    }

    test("should accept known languages and none") {
        service.saveUserSettings(
            1,
            mapOf(UserConfigKeys.Subtitles.PREFERRED_LANGUAGE.key to "ger"),
        )
        verify(store).saveUser(1, mapOf(UserConfigKeys.Subtitles.PREFERRED_LANGUAGE.key to "ger"))

        shouldThrow<IllegalArgumentException> {
            service.saveUserSettings(1, mapOf(UserConfigKeys.Subtitles.PREFERRED_LANGUAGE.key to "klingon"))
        }
    }

    test("should validate number bounds") {
        service.saveUserSettings(1, mapOf(UserConfigKeys.Subtitles.BACKGROUND_OPACITY.key to " 100 "))
        verify(store).saveUser(1, mapOf(UserConfigKeys.Subtitles.BACKGROUND_OPACITY.key to "100"))

        listOf("-1", "101").forEach {
            shouldThrow<IllegalArgumentException> {
                service.saveUserSettings(1, mapOf(UserConfigKeys.Subtitles.BACKGROUND_OPACITY.key to it))
            }.message shouldBe "Invalid value [$it] for [Background opacity (%)] of type INTEGER, min 0, max 100"
        }
    }
})
