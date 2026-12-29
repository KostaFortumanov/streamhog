package me.fortumanov.streamhog.library.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

@Entity
@Immutable
@Table(name = "v_next_up")
data class NextUpView(
    @Id
    @Column(name = "watch_history_id")
    val watchHistoryId: Long,

    @Column(name = "user_id")
    val userId: Long,

    @Column(name = "media_item_id")
    val mediaItemId: Long,
)
