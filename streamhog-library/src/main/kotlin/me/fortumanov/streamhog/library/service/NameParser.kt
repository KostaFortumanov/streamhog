package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.ParsedEpisodeNumbering
import me.fortumanov.streamhog.library.domain.ParsedFileName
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
        Regex("""[Ss](\d+)[Ee](\d+)"""),
    )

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

        val episodeAndSeason = episodeAndSeasonRegex.firstNotNullOfOrNull {
            it.find(path.name)
        }?.groupValues
        val season = seasonFolderRegex.firstNotNullOfOrNull {
            path.parent?.name?.let { seasonFolderPath -> it.find(seasonFolderPath) }
        }?.groupValues?.get(1)?.toIntOrNull()
        val episode = Regex("""(\d+)""").find(path.name)?.groupValues?.get(1)?.toIntOrNull()

        return ParsedEpisodeNumbering(
            season = episodeAndSeason?.get(1)?.toIntOrNull() ?: season ?: 0,
            episode = episodeAndSeason?.get(2)?.toIntOrNull() ?: episode ?: 0,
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
