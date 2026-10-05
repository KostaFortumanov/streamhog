package me.fortumanov.streamhog.opensubtitles.service

import me.fortumanov.streamhog.commons.util.LanguageCodes
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.external.DownloadedSubtitle
import me.fortumanov.streamhog.library.domain.external.ExternalSubtitle
import me.fortumanov.streamhog.library.domain.external.SubtitleSearchQuery
import me.fortumanov.streamhog.library.repository.SubtitleProvider
import me.fortumanov.streamhog.opensubtitles.domain.OpenSubtitlesSubtitle
import me.fortumanov.streamhog.opensubtitles.repository.OpenSubtitlesApi
import org.springframework.stereotype.Service
import java.time.LocalDate

@Service
class OpenSubtitlesProvider(private val api: OpenSubtitlesApi) : SubtitleProvider {

    override val name = NAME

    override fun isConfigured(): Boolean = api.isConfigured

    override fun search(query: SubtitleSearchQuery): List<ExternalSubtitle> =
        api.search(searchParams(query))?.data.orEmpty().mapNotNull(::toExternalSubtitle)

    override fun download(fileId: String): DownloadedSubtitle? =
        api.download(fileId.toLong())?.let { result ->
            DownloadedSubtitle(
                content = result.second,
                extension = result.first.fileName?.substringAfterLast('.', "")?.lowercase()?.ifEmpty { null } ?: "srt",
            )
        }

    companion object {

        const val NAME = "OpenSubtitles"

        fun searchParams(query: SubtitleSearchQuery): Map<String, String> = buildMap {
            query.hash?.let { put("moviehash", it) }
            query.languages.mapNotNull(LanguageCodes::isO1Language).sorted().distinct()
                .takeIf { it.isNotEmpty() }
                ?.let { put("languages", it.joinToString(",")) }

            val imdbId = query.externalIds[ExternalIdType.IMDB]?.let(::imdbNumber)
            val isEpisode = query.seasonNumber != null && query.episodeNumber != null
            val text = query.query

            when {
                text != null -> {
                    put("query", text.lowercase())
                    if (isEpisode) {
                        put("season_number", query.seasonNumber.toString())
                        put("episode_number", query.episodeNumber.toString())
                    }
                }

                isEpisode && imdbId != null -> put("imdb_id", imdbId)

                isEpisode -> {
                    val parentImdbId = query.parentExternalIds[ExternalIdType.IMDB]?.let(::imdbNumber)
                    val parentTmdbId = query.parentExternalIds[ExternalIdType.TMDB]
                    when {
                        parentImdbId != null -> put("parent_imdb_id", parentImdbId)
                        parentTmdbId != null -> put("parent_tmdb_id", parentTmdbId)
                    }
                    put("season_number", query.seasonNumber.toString())
                    put("episode_number", query.episodeNumber.toString())
                }

                imdbId != null -> put("imdb_id", imdbId)

                else -> query.externalIds[ExternalIdType.TMDB]?.let { put("tmdb_id", it) }
            }
        }

        fun toExternalSubtitle(subtitle: OpenSubtitlesSubtitle): ExternalSubtitle? = with(subtitle.attributes) {
            val file = files.firstOrNull() ?: return null
            ExternalSubtitle(
                fileId = file.fileId.toString(),
                source = NAME,
                language = language?.let(LanguageCodes::isO3Language)
                    ?: language?.substringBefore('-')?.let(LanguageCodes::isO3Language),
                release = release?.takeIf { it.isNotBlank() },
                fileName = file.fileName,
                hashMatch = moviehashMatch,
                hearingImpaired = hearingImpaired,
                forced = foreignPartsOnly,
                downloadCount = downloadCount,
                rating = ratings?.takeIf { it > 0 },
                trusted = fromTrusted == true,
                aiTranslated = aiTranslated,
                machineTranslated = machineTranslated,
                uploadDate = uploadDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            )
        }

        /** OpenSubtitles takes imdb ids as plain numbers without the tt prefix */
        private fun imdbNumber(imdbId: String): String? =
            imdbId.removePrefix("tt").trimStart('0').takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
    }
}
