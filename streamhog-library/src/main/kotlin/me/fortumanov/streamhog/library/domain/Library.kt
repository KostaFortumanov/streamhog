package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "libraries")
data class Library(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "slug")
    val slug: String,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    val type: LibraryType,

    @Column(name = "sort")
    val sort: Int,

    @Column(name = "paths", columnDefinition = "text array")
    val paths: List<String>,

    @OneToOne
    @JoinColumn(name = "image_id")
    val image: Image?,

    @Column(name = "date_last_refreshed")
    val dateLastRefreshed: LocalDateTime?,

    @Column(name = "custom_image")
    val customImage: Boolean = false,

    @Column(name = "date_created")
    val dateCreated: LocalDateTime = LocalDateTime.now(),
)
