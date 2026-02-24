package me.fortumanov.streamhog.security.entity

import jakarta.persistence.*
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
)
