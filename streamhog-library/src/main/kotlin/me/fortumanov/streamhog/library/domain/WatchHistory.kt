package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.security.domain.StreamhogUser
import java.time.LocalDateTime

@Entity
@Table(name = "watch_history")
data class WatchHistory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "media_item_id")
    val mediaItem: MediaItem,

    @ManyToOne
    @JoinColumn(name = "user_id")
    val user: StreamhogUser,

    @Column(name = "playback_position_millis")
    val playbackPositionMillis: Long,

    @Column(name = "watched")
    val watched: Boolean,

    @Column(name = "continue_watching")
    val continueWatching: Boolean,

    @Column(name = "play_count")
    val playCount: Int,

    @ManyToOne
    @JoinColumn(name = "audio_stream_id")
    val audioStream: MediaItemStream?,

    @ManyToOne
    @JoinColumn(name = "subtitle_stream_id")
    val subtitleStream: MediaItemStream?,

    @Column(name = "last_streamed")
    val lastStreamed: LocalDateTime?,

    @Column(name = "last_played")
    val lastPlayed: LocalDateTime = LocalDateTime.now(),
) {

    val hasStreamSelection: Boolean
        get() = audioStream != null || subtitleStream != null
}
