package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import java.time.LocalDate

@Entity
@Table(name = "seasons")
data class Season(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "number")
    val number: Int,

    @Column(name = "overview")
    val overview: String?,

    @Column(name = "release_date")
    val releaseDate: LocalDate?,

    @OneToOne
    @JoinColumn(name = "poster_image_id")
    val posterImage: Image?,

    @ManyToOne
    @JoinColumn(name = "tv_show_id")
    val tvShow: TvShow,
)
