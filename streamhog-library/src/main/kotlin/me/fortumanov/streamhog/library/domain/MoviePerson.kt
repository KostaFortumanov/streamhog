package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "movie_people")
data class MoviePerson(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "movie_id")
    val movie: Movie,

    @ManyToOne
    @JoinColumn(name = "person_id")
    val person: Person,

    @Column(name = "role")
    val role: String,

    @Column(name = "sort")
    val sort: Int,
)
