package me.fortumanov.streamhog.library.service

import jakarta.transaction.Transactional
import me.fortumanov.streamhog.commons.util.*
import me.fortumanov.streamhog.configuration.service.UserSubtitlesConfiguration
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.api.ExternalSubtitleResponse
import me.fortumanov.streamhog.library.domain.api.MediaItemDetailsResponse
import me.fortumanov.streamhog.library.domain.api.StreamResponse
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
import java.time.temporal.ChronoUnit
import kotlin.io.path.absolutePathString
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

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
    private val movieService: MovieService,
    private val tvShowService: TvShowService,
    private val mapper: Mapper,
    private val subtitleService: SubtitleService,
    private val subtitlesConfiguration: UserSubtitlesConfiguration,
    private val keyframeService: KeyframeService,
    private val mediaItemLibraryRepository: MediaItemLibraryRepository,
) {

    private val logger = loggerFor<MediaItemService>()

    fun findMediaItemDetails(mediaItemId: Long, user: StreamhogUser): MediaItemDetailsResponse? =
        repository.findByIdOrNull(mediaItemId)?.let { mediaItem ->
            when (mediaItem.type) {
                MediaItemType.MOVIE -> movieDetailsResponse(mediaItem, user)
                MediaItemType.EPISODE -> episodeDetailsResponse(mediaItem, user)
            }
        }

    fun findVideoMediaItemInfo(mediaItemId: Long, user: StreamhogUser): VideoMediaItemInfoResponse? =
        videoMediaItemInfoViewRepository.findByIdOrNull(mediaItemId)?.let { info ->
            val mediaStreams = mediaItemStreamRepository.findByMediaItemId(mediaItemId)
            val streams = mediaStreams.map(::toStreamResponse)
            val chapters = mediaItemChapterRepository.findByMediaItemId(mediaItemId)
            val backdropUrl = mediaItemBackdropUrl(info)
            val watchHistory = watchHistoryRepository.findByMediaItemIdAndUserId(mediaItemId, user.id)
            val previousInTvShow = if (watchHistory?.hasStreamSelection != true) {
                info.tvShowId?.let { watchHistoryRepository.findLastPlayedInTvShow(user.id, it, info.id) }
            } else {
                null
            }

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
                episodeEndNumber = info.episodeEndNumber,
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
                audioStreamId = initialAudioStreamId(mediaStreams, watchHistory, previousInTvShow),
                subtitleStreamId = initialSubtitleStreamId(mediaStreams, watchHistory, previousInTvShow, user.id),
            )
        }

    fun findMediaItemById(mediaItemId: Long): MediaItem? = repository.findByIdOrNull(mediaItemId)

    fun findMediaItemPathById(mediaItemId: Long): String? = repository.findPathById(mediaItemId)

    fun findMediaItemPathsByLibraryId(libraryId: Long): List<MediaItemPath> =
        repository.findPathsByLibraryId(libraryId)

    fun findLibrariesByMediaItemId(mediaItemId: Long): List<Library> =
        mediaItemLibraryRepository.findLibrariesByMediaItemId(mediaItemId)

    @Transactional
    fun scanAndSaveMediaItem(mediaItemPath: Path, subtitlePaths: List<Path>, library: Library): MediaItem? {
        val existingMediaItem = repository.findByPath(mediaItemPath.absolutePathString())
        val fileAttributes = Files.readAttributes(mediaItemPath, BasicFileAttributes::class.java)
        return if (existingMediaItem != null) {
            if (existingMediaItem.type != mediaItemType(library)) {
                logger.warn(
                    "Skipping [{}] in library [{}], it's already a [{}] in another library",
                    mediaItemPath,
                    library.title,
                    existingMediaItem.type,
                )
                return null
            }
            addToLibrary(existingMediaItem, library)
            val mediaItem = updateIfModified(existingMediaItem, mediaItemPath, fileAttributes)
            syncSubtitles(mediaItem, subtitlePaths)
            null
        } else {
            ffProbeService.probeFile(mediaItemPath)?.let { mediaInfo ->
                repository.save(
                    MediaItem(
                        id = 0L,
                        path = mediaItemPath.absolutePathString(),
                        container = mediaInfo.container,
                        durationMillis = mediaInfo.durationMillis,
                        sizeBytes = mediaInfo.sizeBytes,
                        fileHash = fileHash(mediaItemPath),
                        totalBitrate = mediaInfo.totalBitrate,
                        type = mediaItemType(library),
                        mediaType = MediaType.VIDEO,
                        dateCreated = fileAttributes.creationTime().toLocalDateTime(),
                        dateLastModified = lastModified(fileAttributes),
                        dateAdded = LocalDateTime.now(),
                    )
                ).also { mediaItem ->
                    addToLibrary(mediaItem, library)
                    val externalSubtitles = subtitlePaths.mapIndexed { index, path ->
                        subtitleService.parseExternalSubtitle(path, index, mediaItem)
                    }
                    mediaItemStreamRepository.saveAll(
                        mediaInfo.streams.map {
                            toMediaItemStream(it, mediaItem)
                        } + externalSubtitles
                    )
                    mediaItemChapterRepository.saveAll(
                        mediaInfo.chapters.map { toMediaItemChapter(it, mediaItem) }
                    )
                }
            }
        }
    }

    fun findMediaItemStreamByIdAndType(id: Long, type: MediaStreamType): MediaItemStream? =
        mediaItemStreamRepository.findByIdAndType(id, type)

    fun findExternalSubtitles(mediaItem: MediaItem): List<ExternalSubtitleResponse> =
        mediaItemStreamRepository.findAllByMediaItemAndTypeAndExternalIsTrue(mediaItem, MediaStreamType.SUBTITLE)
            .sortedBy { it.index }
            .map {
                ExternalSubtitleResponse(
                    id = it.id,
                    displayLabel = toStreamResponse(it).displayLabel,
                    fileName = it.path?.let { path -> Path.of(path).fileName.toString() }.orEmpty(),
                )
            }

    @Transactional
    fun addExternalSubtitle(mediaItem: MediaItem, subtitlePath: Path): MediaItemStream {
        val existing = mediaItemStreamRepository.findAllByMediaItemAndTypeAndExternalIsTrue(
            mediaItem = mediaItem,
            type = MediaStreamType.SUBTITLE,
        )
        existing.firstOrNull { it.path == subtitlePath.absolutePathString() }?.let { return it }

        val maxIndex = existing.maxOfOrNull { it.index } ?: -1

        return mediaItemStreamRepository.save(
            subtitleService.parseExternalSubtitle(subtitlePath, maxIndex + 1, mediaItem)
        )
    }

    fun removeExternalSubtitle(stream: MediaItemStream) {
        require(stream.external && stream.type == MediaStreamType.SUBTITLE) { "Only external subtitles can be removed" }
        mediaItemStreamRepository.delete(stream)
    }

    private fun mediaItemType(library: Library): MediaItemType = when (library.type) {
        LibraryType.MOVIES -> MediaItemType.MOVIE
        LibraryType.TV_SHOWS -> MediaItemType.EPISODE
    }

    private fun addToLibrary(mediaItem: MediaItem, library: Library) {
        if (!mediaItemLibraryRepository.existsByMediaItemIdAndLibraryId(mediaItem.id, library.id)) {
            mediaItemLibraryRepository.save(MediaItemLibrary(id = 0L, mediaItem = mediaItem, library = library))
        }
    }

    private fun updateIfModified(
        mediaItem: MediaItem,
        mediaItemPath: Path,
        fileAttributes: BasicFileAttributes,
    ): MediaItem {
        val lastModified = lastModified(fileAttributes)
        val sizeChanged = fileAttributes.size() != mediaItem.sizeBytes
        val timeChanged = lastModified != mediaItem.dateLastModified.truncatedTo(ChronoUnit.MILLIS)

        if (!sizeChanged && !timeChanged) {
            if (mediaItem.fileHash != null) return mediaItem
            return fileHash(mediaItemPath)?.let { repository.save(mediaItem.copy(fileHash = it)) } ?: mediaItem
        }

        val fileHash = fileHash(mediaItemPath)
        if (!sizeChanged && fileHash != null && fileHash == mediaItem.fileHash) {
            logger.debug("Media item [{}] has a new modified time but the same content", mediaItemPath)
            return repository.save(mediaItem.copy(dateLastModified = lastModified))
        }

        return updateModifiedMediaItem(mediaItem, mediaItemPath, lastModified, fileHash) ?: mediaItem
    }

    private fun lastModified(fileAttributes: BasicFileAttributes): LocalDateTime =
        fileAttributes.lastModifiedTime().toLocalDateTime().truncatedTo(ChronoUnit.MILLIS)

    private fun fileHash(mediaItemPath: Path): String? = runCatching { MovieHash.compute(mediaItemPath) }
        .onFailure { logger.warn("Hashing [{}] failed with error [{}]", mediaItemPath, it.message) }
        .getOrNull()

    private fun updateModifiedMediaItem(
        mediaItem: MediaItem,
        mediaItemPath: Path,
        lastModified: LocalDateTime,
        fileHash: String?,
    ): MediaItem? {
        val mediaInfo = ffProbeService.probeFile(mediaItemPath)
        if (mediaInfo == null) {
            logger.warn("Probing modified media item [{}] failed, keeping its previous streams", mediaItemPath)
            return null
        }

        logger.info("Updating streams and chapters of modified media item [{}]", mediaItemPath)
        val updated = repository.save(
            mediaItem.copy(
                container = mediaInfo.container,
                durationMillis = mediaInfo.durationMillis,
                sizeBytes = mediaInfo.sizeBytes,
                fileHash = fileHash,
                totalBitrate = mediaInfo.totalBitrate,
                dateLastModified = lastModified,
            )
        )

        val previousStreams = mediaItemStreamRepository.findAllByMediaItemIdOrderByIndex(mediaItem.id)
            .filterNot { it.external }
        val previousByKey = previousStreams.associateBy { Triple(it.index, it.type, it.language) }
        val streams = mediaInfo.streams.map { probed ->
            val stream = toMediaItemStream(probed, updated)
            previousByKey[Triple(stream.index, stream.type, stream.language)]
                ?.let { stream.copy(id = it.id) }
                ?: stream
        }
        val keptIds = streams.map { it.id }.toSet()
        mediaItemStreamRepository.deleteAll(previousStreams.filter { it.id !in keptIds })
        mediaItemStreamRepository.saveAll(streams)

        mediaItemChapterRepository.deleteByMediaItemId(mediaItem.id)
        mediaItemChapterRepository.saveAll(mediaInfo.chapters.map { toMediaItemChapter(it, updated) })

        keyframeService.evictKeyframes(mediaItem.id)
        subtitleService.evictExtractedSubtitles(
            previousStreams.filter { it.type == MediaStreamType.SUBTITLE }.map { it.id }
        )
        return updated
    }

    private fun syncSubtitles(mediaItem: MediaItem, subtitlePaths: List<Path>) {
        val existing = mediaItemStreamRepository.findAllByMediaItemAndTypeAndExternalIsTrue(
            mediaItem = mediaItem,
            type = MediaStreamType.SUBTITLE,
        )
        val existingPaths = existing.map { it.path }.toSet()
        val currentPaths = subtitlePaths.map { it.absolutePathString() }.toSet()

        val toAdd = subtitlePaths.filter { it.absolutePathString() !in existingPaths }
        val toRemove = existing.filter { it.path !in currentPaths }

        if (toAdd.isNotEmpty() || toRemove.isNotEmpty()) {
            mediaItemStreamRepository.deleteAll(toRemove)

            val maxIndex = existing.filter { it !in toRemove }.maxOfOrNull { it.index } ?: -1
            mediaItemStreamRepository.saveAll(
                toAdd.mapIndexed { index, path ->
                    subtitleService.parseExternalSubtitle(path, maxIndex + index + 1, mediaItem)
                }
            )
        }
    }

    private fun movieDetailsResponse(mediaItem: MediaItem, user: StreamhogUser): MediaItemDetailsResponse? =
        movieService.findMovieByMediaItemId(mediaItem.id)?.let { movie ->
            val watchHistory = watchHistoryRepository.findByMediaItemIdAndUserId(mediaItem.id, user.id)
            val backdropUrl = movie.backdrop?.id?.let { imageUrlService.movieImageUrl(movie.id, it) }
            val logoUrl = movie.logo?.id?.let { imageUrlService.movieImageUrl(movie.id, it) }
            val ratings = mapper.toRatingResponse(movieService.findExternalRatingsByMovieId(movie.id))
            val cast = movieService.findMoviePeopleByMovieId(movie.id).map { mapper.toCastResponse(it.person, it.role) }

            MediaItemDetailsResponse(
                mediaItemId = mediaItem.id,
                mediaItemType = mediaItem.type,
                title = movie.title,
                overview = movie.overview,
                duration = formatDuration(mediaItem.durationMillis.milliseconds),
                progressPercentage = progress(
                    durationMillis = mediaItem.durationMillis,
                    positionMillis = watchHistory?.playbackPositionMillis,
                    continueWatching = watchHistory?.continueWatching ?: false,
                ),
                remaining = remaining(mediaItem, watchHistory),
                watched = watchHistory?.watched ?: false,
                parentalRating = movie.parentalRating,
                year = movie.releaseDate?.year?.toString(),
                genres = movieService.findGenreNamesByMovieId(movie.id),
                backdropUrl = backdropUrl,
                logoUrl = logoUrl,
                ratings = ratings,
                features = mediaFeatures(mediaItem),
                cast = cast,
            )
        }

    private fun episodeDetailsResponse(mediaItem: MediaItem, user: StreamhogUser): MediaItemDetailsResponse? =
        tvShowService.findEpisodeByMediaItemId(mediaItem.id)?.let { episode ->
            val watchHistory = watchHistoryRepository.findByMediaItemIdAndUserId(mediaItem.id, user.id)
            val tvShow = episode.season.tvShow
            val backdropUrl = episode.image?.id?.let {
                imageUrlService.episodeImageUrl(episode.id, it)
            } ?: tvShow.backdrop?.id?.let { imageUrlService.tvShowImageUrl(tvShow.id, it) }
            val logoUrl = tvShow.logo?.id?.let { imageUrlService.tvShowImageUrl(tvShow.id, it) }
            val ratings = mapper.toRatingResponse(tvShowService.findExternalRatingsByEpisodeId(episode.id))
            val [mainCast, guestStars] = tvShowService.findEpisodePeopleByEpisodeId(episode.id)
                .partition { it.episodePersonType == EpisodePersonType.MAIN_CAST }
                .map { mapper.toCastResponse(it.person, it.role) }
            val nextUp = tvShowService.findInSeasonAfterEpisode(
                seasonId = episode.season.id,
                episodeNumber = episode.number,
                userId = user.id,
            ).map(mapper::toMediaCardItemResponse)

            MediaItemDetailsResponse(
                mediaItemId = mediaItem.id,
                mediaItemType = mediaItem.type,
                title = episode.title,
                overview = episode.overview,
                duration = formatDuration(mediaItem.durationMillis.milliseconds),
                progressPercentage = progress(
                    durationMillis = mediaItem.durationMillis,
                    positionMillis = watchHistory?.playbackPositionMillis,
                    continueWatching = watchHistory?.continueWatching ?: false,
                ),
                remaining = remaining(mediaItem, watchHistory),
                watched = watchHistory?.watched ?: false,
                parentalRating = tvShow.parentalRating,
                year = episode.releaseDate?.year?.toString(),
                genres = tvShowService.findGenreNamesByTvShowId(tvShow.id),
                backdropUrl = backdropUrl,
                logoUrl = logoUrl,
                ratings = ratings,
                features = mediaFeatures(mediaItem),
                cast = mainCast,
                guestStars = guestStars,
                tvShowId = tvShow.id,
                tvShowTitle = tvShow.title,
                seasonLabel = episode.season.label,
                seasonNumber = episode.season.number,
                episodeNumber = episode.number,
                episodeEndNumber = episode.endNumber,
                nextUp = nextUp,
            )
        }

    private fun mediaFeatures(mediaItem: MediaItem): List<String> {
        val streams = mediaItemStreamRepository.findAllByMediaItemIdOrderByIndex(mediaItem.id)

        val videoStream = streams.firstOrNull { it.type == MediaStreamType.VIDEO }
        val audioStream = streams.firstOrNull { it.type == MediaStreamType.AUDIO }
        val hasSubtitles = streams.any { it.type == MediaStreamType.SUBTITLE }

        return listOfNotNull(
            videoStream?.let(::qualityLabel),
            if (videoStream?.videoRange == VideoRange.HDR) "HDR" else null,
            audioStream?.let(::channelLabel),
            "CC".takeIf { hasSubtitles }
        )
    }

    fun qualityLabel(stream: MediaItemStream): String? {
        val (width, height) = stream
        return if (width != null && height != null) {
            val smallSide = minOf(width, height)
            val largeSide = maxOf(width, height)

            fun near(size: Int, target: Int, tolerance: Double = 0.01): Boolean =
                abs(size - target) <= target * tolerance

            when {
                near(smallSide, 4320) || near(largeSide, 7680) -> "8K"
                near(smallSide, 2160) || near(largeSide, 3840) -> "4K"
                near(smallSide, 1440) || near(largeSide, 2560) -> "2K"
                near(smallSide, 1080) || near(largeSide, 1920) -> "FHD"
                near(smallSide, 720) || near(largeSide, 1280) -> "HD"
                else -> "${smallSide}p"
            }
        } else {
            null
        }
    }

    private fun channelLabel(stream: MediaItemStream): String? = when (stream.channels) {
        1 -> "Mono"
        2 -> "Stereo"
        6 -> "5.1"
        8 -> "7.1"
        null -> stream.channelLayout
        else -> null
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
                external = false,
                path = null,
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

    private fun initialAudioStreamId(
        streams: List<MediaItemStream>,
        watchHistory: WatchHistory?,
        previousInTvShow: WatchHistory?,
    ): Long? {
        if (watchHistory?.hasStreamSelection == true) {
            return watchHistory.audioStream?.id
        }

        val language = previousInTvShow?.audioStream?.language?.let(LanguageCodes::isO3Language) ?: return null
        return streams
            .filter { it.type == MediaStreamType.AUDIO && it.language?.let(LanguageCodes::isO3Language) == language }
            .sortedWith(
                compareBy<MediaItemStream> { it.title?.contains("commentary", ignoreCase = true) == true }
                    .thenByDescending { it.default }
                    .thenBy { it.index }
            )
            .firstOrNull()?.id
    }

    private fun initialSubtitleStreamId(
        streams: List<MediaItemStream>,
        watchHistory: WatchHistory?,
        previousInTvShow: WatchHistory?,
        userId: Long,
    ): Long? {
        val subtitles = streams.filter { it.type == MediaStreamType.SUBTITLE }
        if (watchHistory?.hasStreamSelection == true) {
            return watchHistory.subtitleStream?.id
        }

        if (previousInTvShow != null) {
            val previousSubtitle = previousInTvShow.subtitleStream ?: return null
            subtitleInLanguage(
                subtitles,
                previousSubtitle.language?.let(LanguageCodes::isO3Language),
                previousSubtitle.hearingImpaired,
            )?.let { return it }
        }

        return subtitleInLanguage(subtitles, subtitlesConfiguration.preferredLanguage(userId))
            ?: subtitles.firstOrNull { it.default && it.codec in TEXT_SUBTITLE_CODECS }?.id
    }

    private fun subtitleInLanguage(
        subtitles: List<MediaItemStream>,
        language: String?,
        preferHearingImpaired: Boolean = false,
    ): Long? = language?.let {
        subtitles
            .filter { it.language?.let(LanguageCodes::isO3Language) == language }
            .sortedWith(
                compareBy<MediaItemStream> { it.forced }
                    .thenBy { it.hearingImpaired != preferHearingImpaired }
                    .thenByDescending { it.default }
                    .thenBy { it.codec in PlaybackDecisionService.IMAGE_SUBTITLE_CODECS }
            )
            .firstOrNull()?.id
    }

    private fun toStreamResponse(stream: MediaItemStream) = with(stream) {
        val displayLanguage = language?.let { LanguageCodes.displayLanguage(it) }
        StreamResponse(
            id = id,
            title = title,
            language = displayLanguage,
            default = default,
            forced = forced,
            hearingImpaired = hearingImpaired,
            type = type,
            displayLabel = setOfNotNull(
                title,
                displayLanguage?.takeIf { title?.contains(it, ignoreCase = true) != true },
                "Hearing impaired".takeIf { hearingImpaired },
                "Default".takeIf { default },
                "Forced".takeIf { !default && forced },
            ).joinToString(" - "),
            textStream = codec in TEXT_SUBTITLE_CODECS,
            imageStream = codec in PlaybackDecisionService.IMAGE_SUBTITLE_CODECS,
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

    private fun remaining(mediaItem: MediaItem, watchHistory: WatchHistory?) =
        if (watchHistory?.continueWatching == true) {
            (mediaItem.durationMillis - watchHistory.playbackPositionMillis)
                .takeIf { it > 0 }
                ?.let { formatDuration(it.milliseconds) }
        } else {
            null
        }

    companion object {

        private val TEXT_SUBTITLE_CODECS = setOf("subrip", "webvtt", "ass", "mov_text")
    }
}
