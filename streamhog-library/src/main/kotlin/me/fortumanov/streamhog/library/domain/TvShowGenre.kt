package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "tv_show_genres")
data class TvShowGenre(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "tv_show_id")
    val tvShow: TvShow,

    @ManyToOne
    @JoinColumn(name = "genre_id")
    val genre: Genre,
)
