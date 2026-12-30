package me.fortumanov.streamhog.library.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

@Entity
@Immutable
@Table(name = "v_user_media_access")
@IdClass(UserMediaAccessViewId::class)
data class UserMediaAccessView(
    @Id
    @Column(name = "user_id")
    val userId: Long,

    @Id
    @Column(name = "library_id")
    val libraryId: Long,

    @Id
    @Column(name = "media_item_id")
    val mediaItemId: Long,
)
