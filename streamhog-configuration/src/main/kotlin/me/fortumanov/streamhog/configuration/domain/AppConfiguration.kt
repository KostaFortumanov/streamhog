package me.fortumanov.streamhog.configuration.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "app_configuration")
data class AppConfiguration(
    @Id
    @Column(name = "config_key")
    val key: String,

    @Column(name = "config_value")
    val value: String,
)
