package me.fortumanov.streamhog.library.entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "libraries")
data class Library(
    @Id
    @GeneratedValue(GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    val type: LibraryType,

    @Column(name = "paths", columnDefinition = "text array")
    val paths: List<String>,

    @Column(name = "date_created")
    val dateCreated: LocalDateTime = LocalDateTime.now(),
)
