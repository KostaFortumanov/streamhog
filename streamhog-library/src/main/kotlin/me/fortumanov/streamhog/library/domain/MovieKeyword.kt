package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "movie_keywords")
data class MovieKeyword(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "movie_id")
    val movie: Movie,

    @ManyToOne
    @JoinColumn(name = "keyword_id")
    val keyword: Keyword,
)
