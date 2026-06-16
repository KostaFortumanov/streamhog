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

    @Column(name = "audio_index")
    val audioIndex: Int?,

    @Column(name = "subtitle_index")
    val subtitleIndex: Int?,

    @Column(name = "last_played")
    val lastPlayed: LocalDateTime = LocalDateTime.now(),
)
