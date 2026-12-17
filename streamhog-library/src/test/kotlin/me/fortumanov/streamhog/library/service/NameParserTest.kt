package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.ParsedEpisodeNumbering
import java.nio.file.Path

class NameParserTest : FunSpec({

    val parser = NameParser()
    val tvShowPath = Path.of("/tv/The Office (2005)")

    fun parse(fileName: String) =
        parser.parseSeasonAndEpisode(tvShowPath, tvShowPath.resolve("Season 3").resolve(fileName))

    context("single episode files") {
        listOf(
            "The Office US S03E24.avi" to ParsedEpisodeNumbering(3, 24),
            "The.Office.US.S03.E24.avi" to ParsedEpisodeNumbering(3, 24),
            "The.Office.US.S03E24.1080p.WEB-DL.mkv" to ParsedEpisodeNumbering(3, 24),
            "The.Office.US.S03E24-1080p.mkv" to ParsedEpisodeNumbering(3, 24),
            "The.Office.US.S03E24-720p.mkv" to ParsedEpisodeNumbering(3, 24),
            "The.Office.US.S03E24.English.mkv" to ParsedEpisodeNumbering(3, 24),
            "The Office US S03E24-23.avi" to ParsedEpisodeNumbering(3, 24),
            "Episode 24.avi" to ParsedEpisodeNumbering(3, 24),
        ).forEach { [fileName, expected] ->
            test(fileName) { parse(fileName) shouldBe expected }
        }
    }

    context("multi episode files") {
        listOf(
            "The Office US S03E24-25.avi" to ParsedEpisodeNumbering(3, 24, 25),
            "The Office US S03E24-E25.avi" to ParsedEpisodeNumbering(3, 24, 25),
            "The Office US S03E24E25.avi" to ParsedEpisodeNumbering(3, 24, 25),
            "The.Office.US.s03e24.e25.720p.mkv" to ParsedEpisodeNumbering(3, 24, 25),
            "The Office US S03E24-S03E25.avi" to ParsedEpisodeNumbering(3, 24, 25),
            "The Office US S03E23E24E25.avi" to ParsedEpisodeNumbering(3, 23, 25),
            "The Office US S03E24-E25 - Beach Games.avi" to ParsedEpisodeNumbering(3, 24, 25),
        ).forEach { [fileName, expected] ->
            test(fileName) { parse(fileName) shouldBe expected }
        }
    }
})
