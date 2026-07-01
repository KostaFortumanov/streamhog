package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "movie_external_ratings")
data class MovieExternalRating(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "rating")
    override val rating: String,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    override val type: ExternalRatingType,

    @ManyToOne
    @JoinColumn(name = "movie_id")
    val movie: Movie,
) : Rating
