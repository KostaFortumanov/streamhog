package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.library.converter.ExternalIdsConverter
import me.fortumanov.streamhog.library.converter.MetadataFieldsConverter
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import java.time.LocalDate

@Entity
@Table(name = "episodes")
data class Episode(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "number")
    val number: Int,

    @Column(name = "end_number")
    val endNumber: Int? = null,

    @Column(name = "overview")
    val overview: String?,

    @Column(name = "release_date")
    val releaseDate: LocalDate?,

    @OneToOne
    @JoinColumn(name = "media_item_id")
    val mediaItem: MediaItem,

    @ManyToOne
    @JoinColumn(name = "season_id")
    val season: Season,

    @Lob
    @Column(name = "external_ids")
    @Convert(converter = ExternalIdsConverter::class)
    val externalIds: ExternalIds,

    @OneToOne
    @JoinColumn(name = "image_id")
    val image: Image? = null,

    @Lob
    @Column(name = "locked_fields")
    @Convert(converter = MetadataFieldsConverter::class)
    val lockedFields: Set<MetadataField> = emptySet(),
)
