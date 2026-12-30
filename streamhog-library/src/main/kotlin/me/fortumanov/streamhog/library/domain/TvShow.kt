package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.library.converter.EpisodeOrdersConverter
import me.fortumanov.streamhog.library.converter.MetadataFieldsConverter
import me.fortumanov.streamhog.library.converter.ExternalIdsConverter
import me.fortumanov.streamhog.library.converter.ParentalRatingConverter
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import java.time.LocalDate

@Entity
@Table(name = "tv_shows")
data class TvShow(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "sort_title")
    val sortTitle: String,

    @Column(name = "original_title")
    val originalTitle: String?,

    @Column(name = "overview")
    val overview: String?,

    @Column(name = "parental_rating")
    @Convert(converter = ParentalRatingConverter::class)
    val parentalRating: ParentalRating?,

    @Column(name = "release_date")
    val releaseDate: LocalDate?,

    @Column(name = "runtime")
    val runtime: String?,

    @Column(name = "language")
    val language: String?,

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    val status: TvShowStatus? = null,

    @Column(name = "path")
    val path: String,

    @Lob
    @Column(name = "external_ids")
    @Convert(converter = ExternalIdsConverter::class)
    val externalIds: ExternalIds,

    @OneToOne
    @JoinColumn(name = "poster_image_id")
    val poster: Image? = null,

    @OneToOne
    @JoinColumn(name = "backdrop_image_id")
    val backdrop: Image? = null,

    @OneToOne
    @JoinColumn(name = "thumbnail_image_id")
    val thumbnail: Image? = null,

    @OneToOne
    @JoinColumn(name = "logo_image_id")
    val logo: Image? = null,

    @Lob
    @Column(name = "locked_fields")
    @Convert(converter = MetadataFieldsConverter::class)
    val lockedFields: Set<MetadataField> = emptySet(),

    @Enumerated(EnumType.STRING)
    @Column(name = "episode_order")
    val episodeOrder: EpisodeOrder = EpisodeOrder.AIRED,

    @Lob
    @Column(name = "episode_orders")
    @Convert(converter = EpisodeOrdersConverter::class)
    val episodeOrders: List<EpisodeOrder> = emptyList(),
) {

    @Column(name = "parental_age")
    val parentalAge: Int? = parentalRating?.age
}
