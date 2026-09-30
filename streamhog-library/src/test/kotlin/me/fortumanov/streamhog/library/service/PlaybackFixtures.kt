package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import java.time.LocalDateTime

object PlaybackFixtures {

    val library = Library(
        id = 1L,
        title = "Movies",
        slug = "movies",
        type = LibraryType.MOVIES,
        sort = 0,
        paths = listOf("/media"),
        image = null,
        dateLastRefreshed = null,
    )

    fun mediaItem(path: String = "/media/movie.mkv", durationMillis: Long = 20_000) = MediaItem(
        id = 1L,
        path = path,
        container = "matroska,webm",
        durationMillis = durationMillis,
        sizeBytes = 1_000_000,
        totalBitrate = 8_000_000,
        type = MediaItemType.MOVIE,
        mediaType = MediaType.VIDEO,
        library = library,
        dateCreated = LocalDateTime.now(),
        dateLastModified = LocalDateTime.now(),
        dateAdded = LocalDateTime.now(),
    )

    fun stream(
        id: Long,
        index: Int,
        type: MediaStreamType,
        codec: String,
        mediaItem: MediaItem = mediaItem(),
        profile: String? = null,
        level: Int? = null,
        width: Int? = null,
        height: Int? = null,
        pixelFormat: String? = null,
        bitDepth: Int? = null,
        channels: Int? = null,
        default: Boolean = false,
        external: Boolean = false,
        path: String? = null,
    ) = MediaItemStream(
        id = id,
        index = index,
        codec = codec,
        type = type,
        mediaItem = mediaItem,
        profile = profile,
        level = level,
        width = width,
        height = height,
        pixelFormat = pixelFormat,
        bitDepth = bitDepth,
        channels = channels,
        default = default,
        forced = false,
        hearingImpaired = false,
        language = null,
        title = null,
        external = external,
        path = path,
    )

    fun h264(mediaItem: MediaItem = mediaItem()) = stream(
        id = 10, index = 0, type = MediaStreamType.VIDEO, codec = "h264", mediaItem = mediaItem,
        profile = "High", level = 41, width = 1920, height = 1080, bitDepth = 8,
    )
}
