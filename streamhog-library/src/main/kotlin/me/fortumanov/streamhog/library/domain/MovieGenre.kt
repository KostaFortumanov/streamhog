package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "movie_genres")
data class MovieGenre(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "movie_id")
    val movie: Movie,

    @ManyToOne
    @JoinColumn(name = "genre_id")
    val genre: Genre,
)
