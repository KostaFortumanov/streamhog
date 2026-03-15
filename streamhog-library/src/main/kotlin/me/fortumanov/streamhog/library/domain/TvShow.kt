package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.library.converter.ExternalIdsConverter
import java.time.LocalDate

@Entity
@Table(name = "tv_shows")
data class TvShow(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "original_title")
    val originalTitle: String?,

    @Column(name = "overview")
    val overview: String?,

    @Column(name = "parental_rating")
    val parentalRating: String?,

    @Column(name = "release_date")
    val releaseDate: LocalDate?,

    @Column(name = "runtime")
    val runtime: String?,

    @Column(name = "language")
    val language: String?,

    @Column(name = "country")
    val country: String?,

    @OneToOne
    @JoinColumn(name = "poster_image_id")
    val poster: Image?,

    @OneToOne
    @JoinColumn(name = "backdrop_image_id")
    val backdrop: Image?,

    @OneToOne
    @JoinColumn(name = "thumbnail_image_id")
    val thumbnail: Image?,

    @OneToOne
    @JoinColumn(name = "logo_image_id")
    val logo: Image?,

    @Lob
    @Column(name = "external_ids")
    @Convert(converter = ExternalIdsConverter::class)
    val externalIds: Map<ExternalIdType, String>,
)
