package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "episode_people")
data class EpisodePerson(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "episode_id")
    val episode: Episode,

    @ManyToOne
    @JoinColumn(name = "person_id")
    val person: Person,

    @Column(name = "role")
    val role: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "episode_person_type")
    val episodePersonType: EpisodePersonType,

    @Column(name = "sort")
    val sort: Int,
)
