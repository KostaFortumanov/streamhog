package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "media_item_libraries")
data class MediaItemLibrary(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "media_item_id")
    val mediaItem: MediaItem,

    @ManyToOne
    @JoinColumn(name = "library_id")
    val library: Library,
)
