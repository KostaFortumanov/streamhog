package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "media_item_chapters")
data class MediaItemChapter(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "start_ms")
    val startMillis: Long,

    @ManyToOne
    @JoinColumn(name = "media_item_id")
    val mediaItem: MediaItem,
)
