package me.fortumanov.streamhog.library.domain.playback

import me.fortumanov.streamhog.library.domain.MediaItemStream

data class AudioConditionContext(
    override val codec: String,
    val profile: String?,
    val channels: Int?,
    val sampleRate: Int?,
    val bitrate: Long?,
) : CodecConditionContext {

    companion object {

        fun of(stream: MediaItemStream) = AudioConditionContext(
            codec = stream.codec,
            profile = stream.profile,
            channels = stream.channels,
            sampleRate = stream.sampleRate?.toIntOrNull(),
            bitrate = stream.bitrate,
        )
    }
}
