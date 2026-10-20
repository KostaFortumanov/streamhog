package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.library.converter.ExternalRatingsConverter
import org.hibernate.annotations.Immutable
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Immutable
@Table(name = "v_library_item")
@IdClass(LibraryItemViewId::class)
data class LibraryItemView(
    @Id
    @Column(name = "id")
    val id: Long,

    @Id
    @Column(name = "user_id")
    val userId: Long,

    @Id
    @Column(name = "library_type")
    @Enumerated(EnumType.STRING)
    val libraryType: LibraryType,

    @Column(name = "library_id")
    val libraryId: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "sort_title")
    val sortTitle: String,

    @Column(name = "release_date")
    val releaseDate: LocalDate?,

    @Column(name = "poster_image_id")
    val posterImageId: Long?,

    @Column(name = "backdrop_image_id")
    val backdropImageId: Long?,

    @Column(name = "logo_image_id")
    val logoImageId: Long?,

    @Column(name = "play_media_item_id")
    val playMediaItemId: Long,

    @Column(name = "date_added")
    val dateAdded: LocalDateTime,

    @Column(name = "duration_ms")
    val durationMillis: Long,

    @Column(name = "position_millis")
    val positionMillis: Long,

    @Column(name = "watched")
    val watched: Boolean,

    @Column(name = "continue_watching")
    val continueWatching: Boolean,

    @Column(name = "remaining_items")
    val remainingItems: Long?,

    @Column(name = "total_items")
    val totalItems: Long?,

    @Column(name = "parental_rating")
    val parentalRating: String?,

    @Column(name = "community_rating")
    val communityRating: BigDecimal?,

    @Column(name = "ratings")
    @Convert(converter = ExternalRatingsConverter::class)
    val ratings: ExternalRatings,
)

@Suppress("unused")
class LibraryItemViewId(
    val userId: Long = 0,
    val libraryType: LibraryType? = null,
    val id: Long = 0,
)
