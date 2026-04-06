package me.fortumanov.streamhog.library.service

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.commons.util.toLocalDateTime
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.ffprobe.MediaChapter
import me.fortumanov.streamhog.library.domain.ffprobe.MediaStream
import me.fortumanov.streamhog.library.repository.MediaItemChapterRepository
import me.fortumanov.streamhog.library.repository.MediaItemRepository
import me.fortumanov.streamhog.library.repository.MediaItemStreamRepository
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.time.LocalDateTime
import kotlin.io.path.absolutePathString

@Service
class MediaItemService(
    private val repository: MediaItemRepository,
    private val mediaItemStreamRepository: MediaItemStreamRepository,
    private val mediaItemChapterRepository: MediaItemChapterRepository,
    private val ffProbeService: FfProbeService,
) {

    @Transactional
    fun scanAndSaveMediaItem(path: Path, library: Library): MediaItem? =
        if (repository.existsByPathAndLibraryId(path.absolutePathString(), library.id)) {
            null
        } else {
            ffProbeService.probeFile(path)?.let { mediaInfo ->
                val fileAttributes = Files.readAttributes(path, BasicFileAttributes::class.java)
                repository.save(
                    MediaItem(
                        id = 0L,
                        path = path.absolutePathString(),
                        container = mediaInfo.container,
                        durationMillis = mediaInfo.durationMillis,
                        sizeBytes = mediaInfo.sizeBytes,
                        totalBitrate = mediaInfo.totalBitrate,
                        type = when (library.type) {
                            LibraryType.MOVIES -> MediaItemType.MOVIE
                            LibraryType.TV_SHOWS -> MediaItemType.EPISODE
                        },
                        mediaType = MediaType.VIDEO,
                        library = library,
                        dateCreated = fileAttributes.creationTime().toLocalDateTime(),
                        dateLastModified = fileAttributes.lastModifiedTime().toLocalDateTime(),
                        dateAdded = LocalDateTime.now(),
                    )
                ).also { mediaItem ->
                    mediaItemStreamRepository.saveAll(
                        mediaInfo.streams.map { toMediaItemStream(it, mediaItem) }
                    )
                    mediaItemChapterRepository.saveAll(
                        mediaInfo.chapters.map { toMediaItemChapter(it, mediaItem) }
                    )
                }
            }
        }

    private fun toMediaItemStream(mediaStream: MediaStream, mediaItem: MediaItem): MediaItemStream =
        with(mediaStream) {
            MediaItemStream(
                id = 0,
                index = index,
                codec = codec,
                type = type,
                mediaItem = mediaItem,
                profile = profile,
                level = level,
                codecTag = codecTag,
                width = width,
                height = height,
                aspectRatio = aspectRatio,
                anamorphic = anamorphic,
                interlaced = interlaced,
                averageFrameRate = averageFrameRate,
                realFrameRate = realFrameRate,
                bitrate = bitrate,
                bitDepth = bitDepth,
                videoRange = videoRange,
                videoRangeType = videoRangeType,
                colorSpace = colorSpace,
                colorTransfer = colorTransfer,
                colorPrimaries = colorPrimaries,
                pixelFormat = pixelFormat,
                sampleRate = sampleRate,
                channels = channels,
                channelLayout = channelLayout,
                default = default,
                forced = forced,
                hearingImpaired = hearingImpaired,
                language = language,
                title = title,
            )
        }

    private fun toMediaItemChapter(mediaChapter: MediaChapter, mediaItem: MediaItem) = with(mediaChapter) {
        MediaItemChapter(
            id = 0L,
            title = title,
            startMillis = startMillis,
            mediaItem = mediaItem,
        )
    }
}
