package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "media_items")
data class MediaItem(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "path")
    val path: String,

    @Column(name = "container")
    val container: String,

    @Column(name = "duration_ms")
    val durationMillis: Long,

    @Column(name = "size_bytes")
    val sizeBytes: Long,

    @Column(name = "total_bitrate")
    val totalBitrate: Long,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    val type: MediaItemType,

    @Column(name = "media_type")
    @Enumerated(EnumType.STRING)
    val mediaType: MediaType,

    @ManyToOne
    @JoinColumn(name = "library_id")
    val library: Library,

    @Column(name = "date_created")
    val dateCreated: LocalDateTime,

    @Column(name = "date_last_modified")
    val dateLastModified: LocalDateTime,

    @Column(name = "date_added")
    val dateAdded: LocalDateTime,
)
