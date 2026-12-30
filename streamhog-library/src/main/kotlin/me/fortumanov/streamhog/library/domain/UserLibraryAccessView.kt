package me.fortumanov.streamhog.library.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

@Entity
@Immutable
@Table(name = "v_user_library_access")
@IdClass(UserLibraryAccessViewId::class)
data class UserLibraryAccessView(
    @Id
    @Column(name = "user_id")
    val userId: Long,

    @Id
    @Column(name = "library_id")
    val libraryId: Long,
)
