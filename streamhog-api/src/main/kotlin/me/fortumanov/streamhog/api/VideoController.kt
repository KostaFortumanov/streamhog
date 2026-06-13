package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.VideoMediaItemInfoResponse
import me.fortumanov.streamhog.library.service.MediaItemService
import org.springframework.core.io.FileSystemResource
import org.springframework.http.MediaType
import org.springframework.http.MediaTypeFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.io.File
import kotlin.jvm.optionals.getOrElse

@RestController
@Tag(name = "video")
@RequestMapping("/api/video")
class VideoController(
    val mediaItemService: MediaItemService,
) {

    @GetMapping("/{mediaItemId}")
    fun getMediaItemInfo(
        @PathVariable mediaItemId: Long,
    ): VideoMediaItemInfoResponse = mediaItemService.findVideoMediaItemInfo(mediaItemId)
        ?: throw NotFoundException("Video with id [$mediaItemId] not found")

    @GetMapping("/{mediaItemId}/stream")
    fun getVideo(@PathVariable mediaItemId: Long): ResponseEntity<FileSystemResource> {
        val mediaItemPath = mediaItemService.findMediaItemPathById(mediaItemId)
            ?: throw NotFoundException("Media with id $mediaItemId not found")

        val file = FileSystemResource(File(mediaItemPath))

        return ResponseEntity.ok()
            .contentType(
                MediaTypeFactory.getMediaType(file)
                    .getOrElse { MediaType.APPLICATION_OCTET_STREAM }
            ).body(file)
    }
}
