package me.fortumanov.streamhog.configuration.domain

import jakarta.persistence.*

@Entity
@Table(name = "user_configuration")
data class UserConfiguration(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "user_id")
    val userId: Long,

    @Column(name = "config_key")
    val key: String,

    @Column(name = "config_value")
    val value: String,
)
