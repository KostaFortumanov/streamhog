package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.configuration.domain.LanguageOptions
import me.fortumanov.streamhog.configuration.domain.api.SettingOptionResponse
import me.fortumanov.streamhog.configuration.service.UserSubtitlesConfiguration
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.api.ExternalSubtitleResponse
import me.fortumanov.streamhog.library.domain.api.SubtitleCandidateResponse
import me.fortumanov.streamhog.library.service.LibraryAccessService
import me.fortumanov.streamhog.library.service.MediaItemService
import me.fortumanov.streamhog.library.service.SubtitleManagementService
import me.fortumanov.streamhog.requests.SubtitleDownloadRequest
import me.fortumanov.streamhog.responses.SubtitleLanguagesResponse
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

@RestController
@Tag(name = "admin-subtitles")
@RequestMapping("/api/admin")
class AdminSubtitleController(
    private val mediaItemService: MediaItemService,
    private val subtitleManagementService: SubtitleManagementService,
    private val subtitlesConfiguration: UserSubtitlesConfiguration,
    private val userService: StreamhogUserService,
    private val libraryAccessService: LibraryAccessService,
) {

    @GetMapping("/subtitles/languages")
    fun findSubtitleLanguages(authentication: Authentication): SubtitleLanguagesResponse {
        return SubtitleLanguagesResponse(
            languages = LanguageOptions.languages.map { (value, label) -> SettingOptionResponse(value, label) },
            preferredLanguage = subtitlesConfiguration.preferredLanguage(currentUser(authentication).id),
        )
    }

    @GetMapping("/media/{id}/subtitles")
    fun findExternalSubtitles(@PathVariable id: Long, authentication: Authentication): List<ExternalSubtitleResponse> =
        subtitleManagementService.findExternalSubtitles(findMediaItem(id, authentication))

    @GetMapping("/media/{id}/subtitles/search")
    fun searchSubtitles(
        @PathVariable id: Long,
        @RequestParam(required = false) languages: List<String>?,
        @RequestParam(required = false) query: String?,
        authentication: Authentication,
    ): List<SubtitleCandidateResponse> =
        subtitleManagementService.findCandidates(findMediaItem(id, authentication), languages.orEmpty(), query)

    @PostMapping("/media/{id}/subtitles/download")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun downloadSubtitle(
        @PathVariable id: Long,
        @RequestBody request: SubtitleDownloadRequest,
        authentication: Authentication,
    ) = subtitleManagementService.download(
        mediaItem = findMediaItem(id, authentication),
        providerName = request.source,
        fileId = request.fileId,
        language = request.language,
        forced = request.forced,
        hearingImpaired = request.hearingImpaired,
    )

    @PostMapping("/media/{id}/subtitles/upload", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun uploadSubtitle(
        @PathVariable id: Long,
        @RequestPart("file") file: MultipartFile,
        @RequestParam(required = false) language: String?,
        @RequestParam(defaultValue = "false") forced: Boolean,
        @RequestParam(defaultValue = "false") hearingImpaired: Boolean,
        authentication: Authentication,
    ) = subtitleManagementService.upload(
        mediaItem = findMediaItem(id, authentication),
        content = file.bytes,
        fileName = file.originalFilename,
        language = language,
        forced = forced,
        hearingImpaired = hearingImpaired,
    )

    @DeleteMapping("/media/{id}/subtitles/{streamId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteSubtitle(@PathVariable id: Long, @PathVariable streamId: Long, authentication: Authentication) =
        subtitleManagementService.delete(findMediaItem(id, authentication), streamId)

    private fun findMediaItem(id: Long, authentication: Authentication): MediaItem =
        mediaItemService.findMediaItemById(id)
            ?.takeIf { libraryAccessService.canAccessMediaItem(currentUser(authentication), it.id) }
            ?: throw NotFoundException("Media with id [$id] not found")

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
