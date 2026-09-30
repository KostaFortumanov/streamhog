package me.fortumanov.streamhog.library.domain.playback

import me.fortumanov.streamhog.library.domain.MediaItemStream

data class VideoConditionContext(
    override val codec: String,
    val profile: String?,
    val level: Int?,
    val codecTag: String?,
    val width: Int?,
    val height: Int?,
    val bitDepth: Int?,
    val bitrate: Long?,
    val frameRate: Float?,
    val pixelFormat: String?,
    val videoRange: String?,
    val videoRangeType: String?,
    val interlaced: Boolean,
) : CodecConditionContext {

    companion object {

        fun of(stream: MediaItemStream) = VideoConditionContext(
            codec = stream.codec,
            profile = stream.profile,
            level = stream.level,
            codecTag = stream.codecTag,
            width = stream.width,
            height = stream.height,
            bitDepth = stream.bitDepth,
            bitrate = stream.bitrate,
            frameRate = stream.averageFrameRate ?: stream.realFrameRate,
            pixelFormat = stream.pixelFormat,
            videoRange = stream.videoRange?.name,
            videoRangeType = stream.videoRangeType?.name,
            interlaced = stream.interlaced,
        )
    }
}
