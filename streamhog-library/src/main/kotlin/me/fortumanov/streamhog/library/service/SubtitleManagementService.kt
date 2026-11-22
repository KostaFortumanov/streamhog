package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.LanguageCodes
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.FileExtensions
import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaStreamType
import me.fortumanov.streamhog.library.domain.SubtitleProviderException
import me.fortumanov.streamhog.library.domain.api.ExternalSubtitleResponse
import me.fortumanov.streamhog.library.domain.api.SubtitleCandidateResponse
import me.fortumanov.streamhog.library.domain.external.ExternalSubtitle
import me.fortumanov.streamhog.library.domain.external.SubtitleSearchQuery
import me.fortumanov.streamhog.library.repository.SubtitleProvider
import org.springframework.stereotype.Service
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.UUID
import kotlin.io.path.*

@Service
class SubtitleManagementService(
    private val providers: List<SubtitleProvider>,
    private val mediaItemService: MediaItemService,
    private val movieService: MovieService,
    private val tvShowService: TvShowService,
    private val ffmpegService: FfMpegService,
) {

    private val logger = loggerFor<SubtitleManagementService>()

    fun findExternalSubtitles(mediaItem: MediaItem): List<ExternalSubtitleResponse> =
        mediaItemService.findExternalSubtitles(mediaItem)

    fun findCandidates(mediaItem: MediaItem, languages: List<String>, query: String?): List<SubtitleCandidateResponse> {
        val configured = providers.filter { it.isConfigured() }
        require(configured.isNotEmpty()) { "No subtitle provider is configured, add an OpenSubtitles API key in settings" }

        val searchQuery = searchQuery(mediaItem, languages, query?.trim()?.ifEmpty { null })
        val results = configured.map { provider ->
            runCatching { provider.search(searchQuery) }.onFailure {
                logger.error("Searching subtitles on [{}] failed with error [{}]", provider.name, it.message, it)
            }
        }
        if (results.all { it.isFailure }) {
            throw SubtitleProviderException("Searching subtitles failed: ${results.first().exceptionOrNull()?.message}")
        }

        return results.flatMap { it.getOrDefault(emptyList()) }.sortedWith(
            compareByDescending<ExternalSubtitle> { it.hashMatch }
                .thenByDescending { it.trusted }
                .thenByDescending { it.downloadCount }
        ).map {
            SubtitleCandidateResponse(
                fileId = it.fileId,
                source = it.source,
                language = it.language,
                displayLanguage = it.language?.let(LanguageCodes::displayLanguage),
                release = it.release ?: it.fileName,
                hashMatch = it.hashMatch,
                hearingImpaired = it.hearingImpaired,
                forced = it.forced,
                downloadCount = it.downloadCount,
                rating = it.rating,
                trusted = it.trusted,
                aiTranslated = it.aiTranslated,
                machineTranslated = it.machineTranslated,
                uploadDate = it.uploadDate,
            )
        }
    }

    fun download(
        mediaItem: MediaItem,
        providerName: String,
        fileId: String,
        language: String?,
        forced: Boolean,
        hearingImpaired: Boolean,
    ) {
        val provider = providers.firstOrNull { it.name == providerName && it.isConfigured() }
            ?: throw IllegalArgumentException("Subtitle provider [$providerName] isn't configured")
        val subtitle = runCatching { provider.download(fileId) }.getOrElse {
            logger.error("Downloading subtitle [{}] from [{}] failed with error [{}]", fileId, providerName, it.message, it)
            throw SubtitleProviderException("Downloading subtitle failed: ${it.message}", it)
        } ?: throw SubtitleProviderException("Downloading subtitle [$fileId] from [$providerName] returned nothing")

        saveSubtitle(mediaItem, subtitle.content, subtitle.extension, language, forced, hearingImpaired)
    }

    fun upload(
        mediaItem: MediaItem,
        content: ByteArray,
        fileName: String?,
        language: String?,
        forced: Boolean,
        hearingImpaired: Boolean,
    ) {
        val extension = fileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        saveSubtitle(mediaItem, content, extension, language, forced, hearingImpaired)
    }

    fun delete(mediaItem: MediaItem, streamId: Long) {
        val stream = mediaItemService.findMediaItemStreamByIdAndType(streamId, MediaStreamType.SUBTITLE)
            ?.takeIf { it.mediaItem.id == mediaItem.id && it.external }
            ?: throw IllegalArgumentException("External subtitle [$streamId] not found for media item [${mediaItem.id}]")

        stream.path?.let { Path.of(it).deleteIfExists() }
        mediaItemService.removeExternalSubtitle(stream)
    }

    private fun searchQuery(mediaItem: MediaItem, languages: List<String>, query: String?): SubtitleSearchQuery {
        val hash = runCatching { MovieHash.compute(Path.of(mediaItem.path)) }.getOrElse {
            logger.warn("Hashing [{}] failed with error [{}]", mediaItem.path, it.message)
            null
        }
        val validLanguages = languages.mapNotNull { LanguageCodes.isO3Language(it) }.distinct()

        movieService.findMovieByMediaItemId(mediaItem.id)?.let { movie ->
            return SubtitleSearchQuery(
                hash = hash,
                externalIds = movie.externalIds,
                parentExternalIds = emptyMap(),
                seasonNumber = null,
                episodeNumber = null,
                languages = validLanguages,
                query = query ?: movie.title.takeIf { movie.externalIds.isEmpty() },
            )
        }

        val episode = tvShowService.findEpisodeByMediaItemId(mediaItem.id)
        return SubtitleSearchQuery(
            hash = hash,
            externalIds = episode?.externalIds.orEmpty(),
            parentExternalIds = episode?.season?.tvShow?.externalIds.orEmpty(),
            seasonNumber = episode?.season?.number,
            episodeNumber = episode?.number,
            languages = validLanguages,
            query = query ?: Path.of(mediaItem.path).nameWithoutExtension.takeIf { episode == null },
        )
    }

    private fun saveSubtitle(
        mediaItem: MediaItem,
        content: ByteArray,
        extension: String,
        language: String?,
        forced: Boolean,
        hearingImpaired: Boolean,
    ) {
        require(extension in FileExtensions.SUBTITLE_EXTENSIONS) { "Unsupported subtitle type [$extension]" }
        require(content.isNotEmpty()) { "Subtitle file is empty" }
        require(content.size <= MAX_SUBTITLE_BYTES) { "Subtitle file is larger than 5 MB" }
        val languageCode = language?.takeIf { it.isNotBlank() }?.let {
            requireNotNull(LanguageCodes.isO3Language(it)) { "Unknown language [$it]" }
        }

        val videoPath = Path.of(mediaItem.path)
        val directory = videoPath.parent
        require(directory.isWritable()) { "Directory [$directory] isn't writable" }

        val utf8Content = toUtf8(content)
        val validationFile = createTempFile("streamhog-subtitle-", ".$extension")
        try {
            validationFile.writeBytes(utf8Content)
            requireNotNull(ffmpegService.convertSubtitle(validationFile)) { "Subtitle file couldn't be read" }
        } finally {
            validationFile.deleteIfExists()
        }

        val target = targetPath(videoPath, languageCode, forced, hearingImpaired, extension)
        val tempFile = directory.resolve(".streamhog-${UUID.randomUUID()}.part")
        try {
            tempFile.writeBytes(utf8Content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
            tempFile.moveTo(target, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            tempFile.deleteIfExists()
        }

        logger.info("Saved subtitle [{}] for media item [{}]", target, mediaItem.id)
        mediaItemService.addExternalSubtitle(mediaItem, target)
    }

    companion object {

        private const val MAX_SUBTITLE_BYTES = 5 * 1024 * 1024

        private val FALLBACK_CHARSET = Charset.forName("windows-1252")

        fun targetPath(
            videoPath: Path,
            language: String?,
            forced: Boolean,
            hearingImpaired: Boolean,
            extension: String,
        ): Path {
            val baseName = listOfNotNull(
                videoPath.nameWithoutExtension,
                language,
                "sdh".takeIf { hearingImpaired },
                "forced".takeIf { forced },
            ).joinToString(".")

            return generateSequence(1) { it + 1 }
                .map { counter ->
                    val suffix = if (counter == 1) "" else ".$counter"
                    videoPath.resolveSibling("$baseName$suffix.$extension")
                }
                .first { it.notExists() }
        }

        fun toUtf8(content: ByteArray): ByteArray = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(content))
            content
        } catch (_: CharacterCodingException) {
            String(content, FALLBACK_CHARSET).toByteArray(Charsets.UTF_8)
        }
    }
}
