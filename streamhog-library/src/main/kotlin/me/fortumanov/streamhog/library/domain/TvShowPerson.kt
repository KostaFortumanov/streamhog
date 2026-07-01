package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "tv_show_people")
data class TvShowPerson(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "tv_show_id")
    val tvShow: TvShow,

    @ManyToOne
    @JoinColumn(name = "person_id")
    val person: Person,

    @Column(name = "role")
    val role: String,

    @Column(name = "sort")
    val sort: Int,
)
