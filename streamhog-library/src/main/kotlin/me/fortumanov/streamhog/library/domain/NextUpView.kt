package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import org.hibernate.annotations.Immutable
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

    @Column(name = "last_played")
    val lastPlayed: LocalDateTime,
)
