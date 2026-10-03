package me.fortumanov.streamhog.configuration.repository

import me.fortumanov.streamhog.configuration.domain.UserConfiguration
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.stereotype.Repository

@Repository
interface UserConfigurationRepository : JpaRepository<UserConfiguration, Long> {

    fun findByUserIdAndKey(userId: Long, key: String): UserConfiguration?

    fun findByUserId(userId: Long): List<UserConfiguration>

    @Modifying
    fun deleteByUserIdAndKey(userId: Long, key: String): Int
}
