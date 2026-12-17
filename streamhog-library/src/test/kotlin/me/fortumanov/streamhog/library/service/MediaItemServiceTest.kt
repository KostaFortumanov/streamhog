package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.ffprobe.MediaChapter
import me.fortumanov.streamhog.library.domain.ffprobe.MediaInfo
import me.fortumanov.streamhog.library.domain.ffprobe.MediaStream
import me.fortumanov.streamhog.library.repository.MediaItemChapterRepository
import me.fortumanov.streamhog.library.repository.MediaItemLibraryRepository
import me.fortumanov.streamhog.library.repository.MediaItemRepository
import me.fortumanov.streamhog.library.repository.MediaItemStreamRepository
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.*
import java.nio.file.Files
import java.nio.file.attribute.FileTime
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.io.path.absolutePathString
import kotlin.io.path.setLastModifiedTime
import kotlin.io.path.writeBytes

class MediaItemServiceTest : FunSpec({

    val modifiedAt = Instant.parse("2026-01-02T03:04:05.678Z")
    val library = Library(
        id = 1,
        title = "Movies",
        slug = "movies",
        type = LibraryType.MOVIES,
        sort = 0,
        paths = emptyList(),
        image = null,
        dateLastRefreshed = null,
    )

    fun mediaStream(index: Int, type: MediaStreamType, language: String?) = MediaStream(
        index = index, codec = "codec", type = type, profile = null, level = null, codecTag = null,
        width = null, height = null, aspectRatio = null, anamorphic = false, interlaced = false,
        averageFrameRate = null, realFrameRate = null, bitrate = null, bitDepth = null, videoRange = null,
        videoRangeType = null, colorSpace = null, colorTransfer = null, colorPrimaries = null, pixelFormat = null,
        sampleRate = null, channels = null, channelLayout = null, default = false, forced = false,
        hearingImpaired = false, language = language, title = null,
    )

    class Fixture {
        val repository = mock<MediaItemRepository>()
        val streamRepository = mock<MediaItemStreamRepository>()
        val chapterRepository = mock<MediaItemChapterRepository>()
        val ffProbeService = mock<FfProbeService>()
        val keyframeService = mock<KeyframeService>()
        val subtitleService = mock<SubtitleService>()
        val mediaItemLibraryRepository = mock<MediaItemLibraryRepository>()
        val service = MediaItemService(
            repository, mock(), streamRepository, chapterRepository, mock(), mock(), ffProbeService,
            mock(), mock(), mock(), mock(), subtitleService, mock(), keyframeService, mediaItemLibraryRepository,
        )
    }

    val tempDir = Files.createTempDirectory("media-item-test")
    val video = tempDir.resolve("Movie.mkv").also {
        it.writeBytes(ByteArray(VIDEO_SIZE) { index -> index.toByte() })
        it.setLastModifiedTime(FileTime.from(modifiedAt))
    }
    val videoHash = MovieHash.compute(video)

    val mediaItem = MediaItem(
        id = 7,
        path = video.absolutePathString(),
        container = "matroska",
        durationMillis = 1_000,
        sizeBytes = VIDEO_SIZE.toLong(),
        fileHash = videoHash,
        totalBitrate = 100,
        type = MediaItemType.MOVIE,
        mediaType = MediaType.VIDEO,
        dateCreated = LocalDateTime.now(),
        dateLastModified = LocalDateTime.ofInstant(modifiedAt, ZoneId.systemDefault()),
        dateAdded = LocalDateTime.now(),
    )

    fun stream(id: Long, index: Int, type: MediaStreamType, language: String?) = MediaItemStream(
        id = id, index = index, codec = "codec", type = type, mediaItem = mediaItem, default = false,
        forced = false, hearingImpaired = false, language = language, title = null, external = false, path = null,
    )

    test("shares a media item of another library with an overlapping path") {
        with(Fixture()) {
            val otherLibrary = library.copy(id = 2, title = "More movies", slug = "more-movies")
            `when`(repository.findByPath(mediaItem.path)).thenReturn(mediaItem)

            service.scanAndSaveMediaItem(video, emptyList(), otherLibrary) shouldBe null

            verify(mediaItemLibraryRepository).save(MediaItemLibrary(id = 0, mediaItem = mediaItem, library = otherLibrary))
            verifyNoInteractions(ffProbeService)
        }
    }

    test("doesn't add a media item to a library again") {
        with(Fixture()) {
            `when`(repository.findByPath(mediaItem.path)).thenReturn(mediaItem)
            `when`(mediaItemLibraryRepository.existsByMediaItemIdAndLibraryId(mediaItem.id, library.id)).thenReturn(true)

            service.scanAndSaveMediaItem(video, emptyList(), library)

            verify(mediaItemLibraryRepository, never()).save(any(MediaItemLibrary::class.java))
        }
    }

    test("skips a file that's already a media item of the other type") {
        with(Fixture()) {
            val tvShows = library.copy(id = 3, title = "Tv shows", slug = "tv-shows", type = LibraryType.TV_SHOWS)
            `when`(repository.findByPath(mediaItem.path)).thenReturn(mediaItem)

            service.scanAndSaveMediaItem(video, emptyList(), tvShows) shouldBe null

            verifyNoInteractions(mediaItemLibraryRepository, ffProbeService)
        }
    }

    test("doesn't probe unchanged files again") {
        with(Fixture()) {
            `when`(repository.findByPath(mediaItem.path)).thenReturn(mediaItem)

            service.scanAndSaveMediaItem(video, emptyList(), library) shouldBe null

            verifyNoInteractions(ffProbeService, keyframeService)
            verify(repository, never()).save(any(MediaItem::class.java))
        }
    }

    test("stores the hash of unchanged files scanned before hashes were stored") {
        with(Fixture()) {
            `when`(repository.findByPath(mediaItem.path))
                .thenReturn(mediaItem.copy(fileHash = null))
            `when`(repository.save(any(MediaItem::class.java))).thenAnswer { it.getArgument(0) }

            service.scanAndSaveMediaItem(video, emptyList(), library)

            verify(repository).save(mediaItem)
            verifyNoInteractions(ffProbeService, keyframeService)
        }
    }

    test("only stores the new modified time when the hash is the same") {
        with(Fixture()) {
            val shifted = mediaItem.copy(dateLastModified = mediaItem.dateLastModified.minusHours(1))
            `when`(repository.findByPath(mediaItem.path)).thenReturn(shifted)
            `when`(repository.save(any(MediaItem::class.java))).thenAnswer { it.getArgument(0) }

            service.scanAndSaveMediaItem(video, emptyList(), library)

            verify(repository).save(mediaItem)
            verifyNoInteractions(ffProbeService, keyframeService)
        }
    }

    test("probes files again when the modified time and the hash changed") {
        with(Fixture()) {
            `when`(repository.findByPath(mediaItem.path)).thenReturn(
                mediaItem.copy(dateLastModified = mediaItem.dateLastModified.minusHours(1), fileHash = "0")
            )

            service.scanAndSaveMediaItem(video, emptyList(), library)

            verify(ffProbeService).probeFile(video)
        }
    }

    test("probes modified files again, keeps matching stream ids and clears caches") {
        with(Fixture()) {
            val stale = mediaItem.copy(sizeBytes = 4, fileHash = null)
            `when`(repository.findByPath(mediaItem.path)).thenReturn(stale)
            `when`(repository.save(any(MediaItem::class.java))).thenAnswer { it.getArgument(0) }
            `when`(streamRepository.findAllByMediaItemIdOrderByIndex(mediaItem.id)).thenReturn(
                listOf(
                    stream(10, 0, MediaStreamType.VIDEO, null),
                    stream(11, 1, MediaStreamType.AUDIO, "eng"),
                    stream(12, 2, MediaStreamType.SUBTITLE, "fre"),
                )
            )
            `when`(ffProbeService.probeFile(video)).thenReturn(
                MediaInfo(
                    container = "matroska",
                    durationMillis = 2_000,
                    sizeBytes = VIDEO_SIZE.toLong(),
                    totalBitrate = 200,
                    streams = listOf(
                        mediaStream(0, MediaStreamType.VIDEO, null),
                        mediaStream(1, MediaStreamType.AUDIO, "eng"),
                        mediaStream(2, MediaStreamType.AUDIO, "ger"),
                    ),
                    chapters = listOf(MediaChapter("Intro", 0)),
                )
            )

            service.scanAndSaveMediaItem(video, emptyList(), library) shouldBe null

            val savedItem = ArgumentCaptor.forClass(MediaItem::class.java)
            verify(repository).save(savedItem.capture())
            savedItem.value.durationMillis shouldBe 2_000
            savedItem.value.sizeBytes shouldBe VIDEO_SIZE.toLong()
            savedItem.value.fileHash shouldBe videoHash
            savedItem.value.dateLastModified shouldBe mediaItem.dateLastModified

            @Suppress("UNCHECKED_CAST")
            val savedStreams = ArgumentCaptor.forClass(List::class.java) as ArgumentCaptor<List<MediaItemStream>>
            verify(streamRepository).saveAll(savedStreams.capture())
            savedStreams.value.map { it.id } shouldContainExactly listOf(10L, 11L, 0L)

            @Suppress("UNCHECKED_CAST")
            val deletedStreams = ArgumentCaptor.forClass(List::class.java) as ArgumentCaptor<List<MediaItemStream>>
            verify(streamRepository).deleteAll(deletedStreams.capture())
            deletedStreams.value.map { it.id } shouldContainExactly listOf(12L)

            verify(chapterRepository).deleteByMediaItemId(mediaItem.id)
            verify(keyframeService).evictKeyframes(mediaItem.id)
            verify(subtitleService).evictExtractedSubtitles(listOf(12L))
        }
    }

    test("keeps the previous streams when the modified file can't be probed") {
        with(Fixture()) {
            `when`(repository.findByPath(mediaItem.path))
                .thenReturn(mediaItem.copy(sizeBytes = 1))

            service.scanAndSaveMediaItem(video, emptyList(), library) shouldBe null

            verify(ffProbeService).probeFile(video)
            verify(repository, never()).save(any(MediaItem::class.java))
            verifyNoInteractions(keyframeService)
        }
    }
})

private const val VIDEO_SIZE = 70_000
