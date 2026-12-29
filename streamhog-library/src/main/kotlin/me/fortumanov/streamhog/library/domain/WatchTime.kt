package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.security.domain.StreamhogUser
import java.time.LocalDate

@Entity
@Table(name = "watch_time")
data class WatchTime(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "user_id")
    val user: StreamhogUser,

    @ManyToOne
    @JoinColumn(name = "media_item_id")
    val mediaItem: MediaItem,

    @Column(name = "watched_on")
    val watchedOn: LocalDate,

    @Column(name = "watched_millis")
    val watchedMillis: Long,
)
