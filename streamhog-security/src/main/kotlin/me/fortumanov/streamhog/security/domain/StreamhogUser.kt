package me.fortumanov.streamhog.security.domain

import jakarta.persistence.*
import me.fortumanov.streamhog.security.converter.UserPermissionsConverter
import java.time.LocalDateTime

@Entity
@Table(name = "users")
data class StreamhogUser(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "username")
    val username: String,

    @Column(name = "password")
    val password: String,

    @Column(name = "role")
    @Enumerated(EnumType.STRING)
    val role: UserRole,

    @Column(name = "date_created")
    val dateCreated: LocalDateTime = LocalDateTime.now(),

    @Column(name = "permissions")
    @Convert(converter = UserPermissionsConverter::class)
    val permissions: Set<UserPermission> = emptySet(),

    @Column(name = "all_libraries")
    val allLibraries: Boolean = true,

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_libraries", joinColumns = [JoinColumn(name = "user_id")])
    @Column(name = "library_id")
    val libraryIds: Set<Long> = emptySet(),

    @Column(name = "max_parental_age")
    val maxParentalAge: Int? = null,

    @Column(name = "allow_unrated")
    val allowUnrated: Boolean = false,
) {

    val effectivePermissions: Set<UserPermission>
        get() = if (role == UserRole.ADMIN) UserPermission.entries.toSet() else permissions

    val canAccessAllLibraries: Boolean
        get() = role == UserRole.ADMIN || allLibraries

    val canAccessAllMedia: Boolean
        get() = role == UserRole.ADMIN || (allLibraries && maxParentalAge == null)
}
