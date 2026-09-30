package me.fortumanov.streamhog.library.domain.playback

import me.fortumanov.streamhog.library.domain.MediaItem
import me.fortumanov.streamhog.library.domain.MediaItemStream

data class PlaybackDecision(
    val method: PlaybackMethod,
    val mediaItem: MediaItem,
    val videoStream: MediaItemStream,
    val audioStream: MediaItemStream?,
    val burnInSubtitleStream: MediaItemStream?,
    val videoAction: StreamAction,
    val audioAction: StreamAction,
    val reasons: Set<TranscodeReason>,
)
