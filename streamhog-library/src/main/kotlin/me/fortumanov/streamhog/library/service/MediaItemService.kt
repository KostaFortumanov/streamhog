package me.fortumanov.streamhog.library.service

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.commons.util.toLocalDateTime
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.api.VideoMediaItemInfoResponse
import me.fortumanov.streamhog.library.domain.ffprobe.MediaChapter
import me.fortumanov.streamhog.library.domain.ffprobe.MediaStream
import me.fortumanov.streamhog.library.repository.*
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.time.LocalDateTime
import kotlin.io.path.absolutePathString

@Service
class MediaItemService(
    private val repository: MediaItemRepository,
    private val videoMediaItemInfoViewRepository: VideoMediaItemInfoViewRepository,
    private val mediaItemStreamRepository: MediaItemStreamRepository,
    private val mediaItemChapterRepository: MediaItemChapterRepository,
    private val episodeRepository: EpisodeRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val ffProbeService: FfProbeService,
    private val imageUrlService: ImageUrlService,
) {

    fun findVideoMediaItemInfo(mediaItemId: Long, user: StreamhogUser): VideoMediaItemInfoResponse? =
        videoMediaItemInfoViewRepository.findByIdOrNull(mediaItemId)?.let { info ->
            val streams = mediaItemStreamRepository.findByMediaItemId(mediaItemId)
            val chapters = mediaItemChapterRepository.findByMediaItemId(mediaItemId)
            val backdropUrl = mediaItemBackdropUrl(info)
            val watchHistory = watchHistoryRepository.findByMediaItemIdAndUserId(mediaItemId, user.id)

            VideoMediaItemInfoResponse(
                id = info.id,
                type = info.type,
                durationMillis = info.durationMillis,
                title = info.title,
                overview = info.overview,
                movieId = info.movieId,
                tvShowId = info.tvShowId,
                tvShowTitle = info.tvShowTitle,
                seasonNumber = info.seasonNumber,
                episodeNumber = info.episodeNumber,
                previousMediaItemId = info.withEpisodeIds(episodeRepository::findPrevEpisodeMediaItemId),
                nextMediaItemId = info.withEpisodeIds(episodeRepository::findNextEpisodeMediaItemId),
                chapters = chapters,
                subtitleStreams = streams.filter { it.type == MediaStreamType.SUBTITLE },
                audioStreams = streams.filter { it.type == MediaStreamType.AUDIO },
                backdropUrl = backdropUrl,
                playbackPositionMillis = if (watchHistory?.continueWatching == true) {
                    watchHistory.playbackPositionMillis
                } else {
                    0
                },
            )
        }

    fun findMediaItemById(mediaItemId: Long): MediaItem? = repository.findByIdOrNull(mediaItemId)

    fun findMediaItemPathById(mediaItemId: Long): String? = repository.findPathById(mediaItemId)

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

    private fun mediaItemBackdropUrl(info: VideoMediaItemInfoView): String? = info.backdropId?.let { backdropId ->
        when (info.type) {
            MediaItemType.MOVIE -> info.movieId?.let {
                imageUrlService.movieImageUrl(it, backdropId)
            }

            MediaItemType.EPISODE -> info.tvShowId?.let {
                imageUrlService.tvShowImageUrl(it, backdropId)
            }
        }
    }
}
