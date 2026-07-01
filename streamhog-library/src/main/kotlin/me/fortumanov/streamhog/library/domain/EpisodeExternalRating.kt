package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "episode_external_ratings")
data class EpisodeExternalRating(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "rating")
    override val rating: String,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    override val type: ExternalRatingType,

    @ManyToOne
    @JoinColumn(name = "episode_id")
    val episode: Episode,
) : Rating
