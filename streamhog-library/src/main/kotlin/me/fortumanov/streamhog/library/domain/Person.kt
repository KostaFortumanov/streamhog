package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.library.converter.ExternalIdsConverter
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import java.time.LocalDate

@Entity
@Table(name = "people")
data class Person(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "name")
    val name: String,

    @Column(name = "overview")
    val overview: String?,

    @Column(name = "birthday")
    val birthday: LocalDate?,

    @Column(name = "deathday")
    val deathday: LocalDate?,

    @Column(name = "birthplace")
    val birthplace: String?,

    @Lob
    @Column(name = "external_ids")
    @Convert(converter = ExternalIdsConverter::class)
    val externalIds: ExternalIds,

    @OneToOne
    @JoinColumn(name = "image_id")
    val image: Image? = null,
)
