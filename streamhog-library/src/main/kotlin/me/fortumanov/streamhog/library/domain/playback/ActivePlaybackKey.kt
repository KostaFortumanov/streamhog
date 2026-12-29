package me.fortumanov.streamhog.library.domain.playback

data class ActivePlaybackKey(val sessionId: Long, val mediaItemId: Long) {

    val id: String get() = "$sessionId-$mediaItemId"
}
