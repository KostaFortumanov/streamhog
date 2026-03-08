package me.fortumanov.streamhog.library.domain

// TODO separate
// TODO Are these entities?
data class MediaInfo(
    val container: String,
    val durationMillis: Long,
    val sizeBytes: Long,
    val totalBitrate: Long,
    val streams: List<MediaStream>,
    val chapters: List<MediaChapter>,
)

data class MediaStream(
    val index: Int,
    val codec: String,
    val type: MediaStreamType,
    val profile: String?,
    val level: Int?,
    val codecTag: String?,
    val width: Int?,
    val height: Int?,
    val aspectRatio: String?,
    val anamorphic: Boolean,
    val interlaced: Boolean,
    val averageFrameRate: Float?,
    val realFrameRate: Float?,
    val bitrate: Long?,
    val bitDepth: Int?,
    val videoRange: VideoRange?,
    val videoRangeType: VideoRangeType?,
    val colorSpace: String?,
    val colorTransfer: String?,
    val colorPrimaries: String?,
    val pixelFormat: String?,
    val sampleRate: String?,
    val channels: Int?,
    val channelLayout: String?,
    val default: Boolean,
    val forced: Boolean,
    val hearingImpaired: Boolean,
    val language: String?,
    val title: String?,
)

data class MediaChapter(
    val title: String,
    val startMillis: Long,
)

enum class MediaStreamType {
    VIDEO,
    AUDIO,
    SUBTITLE,
}

enum class VideoRange {
    SDR,
    HDR,
}

enum class VideoRangeType {
    SDR,
    HDR10,
    HLG
}
