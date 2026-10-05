package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.service.SubtitleManagementService.Companion.targetPath
import me.fortumanov.streamhog.library.service.SubtitleManagementService.Companion.toUtf8
import java.nio.file.Files
import kotlin.io.path.createFile
import kotlin.io.path.name

class SubtitleManagementServiceTest : FunSpec({

    context("targetPath") {

        val tempDir = Files.createTempDirectory("subtitle-target-test")
        val video = tempDir.resolve("Movie (2020).mkv")

        test("tags language, hearing impaired and forced") {
            targetPath(video, "eng", forced = true, hearingImpaired = true, extension = "srt").name shouldBe
                    "Movie (2020).eng.sdh.forced.srt"
        }

        test("without language") {
            targetPath(video, null, forced = false, hearingImpaired = false, extension = "vtt").name shouldBe
                    "Movie (2020).vtt"
        }

        test("adds a counter when the file exists") {
            tempDir.resolve("Movie (2020).ger.srt").createFile()
            tempDir.resolve("Movie (2020).ger.2.srt").createFile()

            targetPath(video, "ger", forced = false, hearingImpaired = false, extension = "srt").name shouldBe
                    "Movie (2020).ger.3.srt"
        }

        test("target names are parsed back to the same tags") {
            val parsed = NameParser().parseSubtitle(
                targetPath(video, "fre", forced = true, hearingImpaired = true, extension = "srt"),
                video,
            )

            parsed.language shouldBe "fre"
            parsed.forced shouldBe true
            parsed.hearingImpaired shouldBe true
            parsed.title shouldBe null
        }
    }

    context("toUtf8") {

        test("keeps utf-8") {
            val utf8 = "Grüße – ok".toByteArray(Charsets.UTF_8)
            toUtf8(utf8) shouldBe utf8
        }

        test("converts windows-1252") {
            val legacy = "Grüße".toByteArray(charset("windows-1252"))
            String(toUtf8(legacy), Charsets.UTF_8) shouldBe "Grüße"
        }
    }
})
