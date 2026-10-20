package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.library.converter.MetadataFieldsConverter
import java.time.LocalDate

@Entity
@Table(name = "seasons")
data class Season(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "number")
    val number: Int,

    @Column(name = "overview")
    val overview: String?,

    @Column(name = "release_date")
    val releaseDate: LocalDate?,

    @ManyToOne
    @JoinColumn(name = "tv_show_id")
    val tvShow: TvShow,

    @OneToOne
    @JoinColumn(name = "image_id")
    val image: Image? = null,

    @Lob
    @Column(name = "locked_fields")
    @Convert(converter = MetadataFieldsConverter::class)
    val lockedFields: Set<MetadataField> = emptySet(),
) {

    val label: String
        get() = if (number == 0) "Specials" else "Season $number"
}
