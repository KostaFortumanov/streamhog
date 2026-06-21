package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Immutable
@Table(name = "v_next_up")
data class NextUpView(
    @Id
    @Column(name = "watch_history_id")
    val watchHistoryId: Long,

    @Column("user_id")
    val userId: Long,

    @Column(name = "media_item_id")
    val mediaItemId: Long,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    val type: MediaItemType,

    @Column(name = "duration_ms")
    val durationMillis: Long,

    @Column(name = "last_played")
    val lastPlayed: LocalDateTime,

    @Column(name = "release_date")
    val releaseDate: LocalDate?,

    @Column(name = "tv_show_id")
    val tvShowId: Long?,

    @Column(name = "tv_show_title")
    val tvShowTitle: String?,

    @Column(name = "tv_show_thumbnail_id")
    val tvShowThumbnailId: Long?,

    @Column(name = "season_number")
    val seasonNumber: Int?,

    @Column(name = "episode_id")
    val episodeId: Long?,

    @Column(name = "episode_number")
    val episodeNumber: Int?,

    @Column(name = "episode_thumbnail_id")
    val episodeThumbnailId: Long?,

    @Column(name = "episode_title")
    val episodeTitle: String?,
)
