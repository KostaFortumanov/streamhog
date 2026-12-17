package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.LanguageCodes
import me.fortumanov.streamhog.library.domain.ParsedEpisodeNumbering
import me.fortumanov.streamhog.library.domain.ParsedFileName
import me.fortumanov.streamhog.library.domain.ParsedSubtitle
import org.springframework.stereotype.Service
import java.nio.file.Path
import java.text.Normalizer
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.relativeTo

@Service
class NameParser {

    val movieRegex = listOf(
        // Movie Name (year)
        Regex("""^(.*?)\s*\((\d{4})\)"""),
        // Movie.Name.year
        Regex("""^(.*?)\.(\d{4})"""),
    )

    val seasonFolderRegex = listOf(
        Regex("""[Ss]eason\s*(\d+)""")
    )

    val episodeAndSeasonRegex = listOf(
        Regex("""[Ss](\d+)[Ee](\d+)"""),
        Regex("""[Ss](\d+)\.[Ee](\d+)"""),
    )

    // S03E24E25
    // S03E24-E25
    // S03E24.E25
    // S03E24_E25
    // S03E24-25
    // S03E24-S03E25
    // S03E23E24E25
    val episodeRangeContinuationRegex = Regex("""(?:[-_.]?[Ee]|-|-[Ss]\d+[Ee])(\d{1,3})(?![\dpPiIkK])""")

    fun parseNameAndYear(filePath: Path, libraryPaths: List<String>): ParsedFileName {
        val libraryPath = libraryPaths.map { Path.of(it) }.firstOrNull { filePath.startsWith(it) }
        val path = libraryPath?.let { filePath.relativeTo(libraryPath) } ?: filePath

        val groupValues = movieRegex.firstNotNullOfOrNull {
            path.parent?.name?.let { parentPath -> it.find(parentPath) } ?: it.find(path.name)
        }?.groupValues

        return ParsedFileName(
            title = (groupValues?.get(1) ?: path.parent?.name ?: path.nameWithoutExtension).replace(".", " "),
            year = groupValues?.get(2),
        )
    }

    fun parseSeasonAndEpisode(tvShowPath: Path, episodePath: Path): ParsedEpisodeNumbering {
        val path = episodePath.relativeTo(tvShowPath)

        val episodeAndSeasonMatch = episodeAndSeasonRegex.firstNotNullOfOrNull {
            it.find(path.name)
        }
        val episodeAndSeason = episodeAndSeasonMatch?.groupValues
        val season = seasonFolderRegex.firstNotNullOfOrNull {
            path.parent?.name?.let { seasonFolderPath -> it.find(seasonFolderPath) }
        }?.groupValues?.get(1)?.toIntOrNull()
        val episode = Regex("""(\d+)""").find(path.name)?.groupValues?.get(1)?.toIntOrNull()

        val parsedEpisode = episodeAndSeason?.get(2)?.toIntOrNull() ?: episode ?: 0

        return ParsedEpisodeNumbering(
            season = episodeAndSeason?.get(1)?.toIntOrNull() ?: season ?: 0,
            episode = parsedEpisode,
            endEpisode = episodeAndSeasonMatch?.let { parseEndEpisode(path.name, it.range.last + 1, parsedEpisode) },
        )
    }

    private fun parseEndEpisode(fileName: String, startIndex: Int, episode: Int): Int? =
        generateSequence(episodeRangeContinuationRegex.matchAt(fileName, startIndex)) {
            episodeRangeContinuationRegex.matchAt(fileName, it.range.last + 1)
        }.lastOrNull()
            ?.groupValues?.get(1)?.toInt()
            ?.takeIf { it > episode }

    fun parseSubtitle(subtitlePath: Path, mediaPath: Path): ParsedSubtitle {
        val defaultTag = "default"
        val forcedTags = setOf("forced", "foreign")
        val hearingImpairedTags = setOf("sdh", "cc")
        val hearingImpairedOrHindiTag = "hi"

        val tags = subtitlePath.nameWithoutExtension
            .drop(mediaPath.nameWithoutExtension.length)
            .split('.')

        val hasHearingImpairedOrHindiTag = tags.contains(hearingImpairedOrHindiTag)

        val taggedLanguage = tags.filter { it != hearingImpairedOrHindiTag }
            .firstOrNull { LanguageCodes.isO3Language(it) != null }

        val language = if (taggedLanguage == null && hasHearingImpairedOrHindiTag) {
            hearingImpairedOrHindiTag
        } else {
            taggedLanguage
        }

        val knownTags = forcedTags + hearingImpairedTags + defaultTag + language + hearingImpairedOrHindiTag
        val title = tags
            .filter { it !in knownTags }
            .joinToString(" ")
            .trim().ifEmpty { null }

        return ParsedSubtitle(
            default = tags.contains(defaultTag),
            forced = tags.any { it in forcedTags },
            hearingImpaired = tags.any { it in hearingImpairedTags } || (hasHearingImpairedOrHindiTag && taggedLanguage != null),
            language = language?.let { LanguageCodes.isO3Language(it) },
            title = title,
        )
    }

    fun cleanSortName(name: String): String {
        val strippedDiacritics = Normalizer.normalize(name, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()

        val removedNonAlphaNumeric = strippedDiacritics.replace("&", " and ")
            .replace(Regex("[^a-z0-9]+"), " ")

        val trimmed = removedNonAlphaNumeric.trim()

        val paddedLeadingNumber = trimmed.replace(Regex("""^\d+""")) { it.value.padStart(10, '0') }

        val leadingArticleToRemove = setOf("a ", "an ", "the ").firstOrNull { paddedLeadingNumber.startsWith(it) }

        return leadingArticleToRemove?.let {
            paddedLeadingNumber.removePrefix(it)
        } ?: paddedLeadingNumber
    }
}
