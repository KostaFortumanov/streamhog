package me.fortumanov.streamhog.security.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "sessions")
data class StreamhogSession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "user_id")
    val user: StreamhogUser,

    @Column(name = "token")
    val token: String,

    @Column(name = "device_name")
    val deviceName: String,

    @Column(name = "date_created")
    val dateCreated: LocalDateTime = LocalDateTime.now(),

    @Column(name = "last_used")
    val lastUsed: LocalDateTime? = null,
)
