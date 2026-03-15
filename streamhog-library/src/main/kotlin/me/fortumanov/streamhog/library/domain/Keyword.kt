package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "keywords")
data class Keyword(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "name")
    val name: String,
)
