package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "tv_show_external_ratings")
data class TvShowExternalRating(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "rating")
    override val rating: String,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    override val type: ExternalRatingType,

    @ManyToOne
    @JoinColumn(name = "tv_show_id")
    val tvShow: TvShow,
) : Rating
