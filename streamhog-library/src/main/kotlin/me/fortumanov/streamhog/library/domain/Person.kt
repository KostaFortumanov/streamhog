package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.library.converter.ExternalIdsConverter
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "people")
data class Person(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "name")
    val name: String,

    @Lob
    @Column(name = "external_ids")
    @Convert(converter = ExternalIdsConverter::class)
    val externalIds: ExternalIds,

    @Column(name = "overview")
    val overview: String? = null,

    @Column(name = "birthday")
    val birthday: LocalDate? = null,

    @Column(name = "deathday")
    val deathday: LocalDate? = null,

    @Column(name = "birthplace")
    val birthplace: String? = null,

    @OneToOne
    @JoinColumn(name = "image_id")
    val image: Image? = null,

    @Column(name = "has_external_data")
    val hasExternalData: Boolean = false,

    @Column(name = "date_last_modified")
    val dateLastModified: LocalDateTime? = null,
)
