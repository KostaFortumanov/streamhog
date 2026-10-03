package me.fortumanov.streamhog.configuration.repository

import me.fortumanov.streamhog.configuration.domain.AppConfiguration
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface AppConfigurationRepository : JpaRepository<AppConfiguration, String>
