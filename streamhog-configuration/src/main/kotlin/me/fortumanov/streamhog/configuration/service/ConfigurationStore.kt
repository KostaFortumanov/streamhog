package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.configuration.domain.AppConfiguration
import me.fortumanov.streamhog.configuration.domain.UserConfiguration
import me.fortumanov.streamhog.configuration.repository.AppConfigurationRepository
import me.fortumanov.streamhog.configuration.repository.UserConfigurationRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
internal class ConfigurationStore(
    private val appConfigurationRepository: AppConfigurationRepository,
    private val userConfigurationRepository: UserConfigurationRepository,
) {

    @Cacheable(CacheKeys.CONFIGURATION)
    fun value(key: String): String? = appConfigurationRepository.findByIdOrNull(key)?.value

    @Cacheable(CacheKeys.USER_CONFIGURATION)
    fun userValue(userId: Long, key: String): String? =
        userConfigurationRepository.findByUserIdAndKey(userId, key)?.value

    fun values(): Map<String, String> = appConfigurationRepository.findAll().associate { it.key to it.value }

    fun userValues(userId: Long): Map<String, String> =
        userConfigurationRepository.findByUserId(userId).associate { it.key to it.value }

    @Transactional
    @CacheEvict(CacheKeys.CONFIGURATION, allEntries = true)
    fun save(values: Map<String, String?>) {
        values.forEach { (key, value) ->
            if (value == null) {
                appConfigurationRepository.deleteById(key)
            } else {
                appConfigurationRepository.save(AppConfiguration(key = key, value = value))
            }
        }
    }

    @Transactional
    @CacheEvict(CacheKeys.USER_CONFIGURATION, allEntries = true)
    fun saveUser(userId: Long, values: Map<String, String?>) {
        values.forEach { (key, value) ->
            val existing = userConfigurationRepository.findByUserIdAndKey(userId, key)
            when {
                value == null -> userConfigurationRepository.deleteByUserIdAndKey(userId, key)
                existing != null -> userConfigurationRepository.save(existing.copy(value = value))
                else -> userConfigurationRepository.save(UserConfiguration(userId = userId, key = key, value = value))
            }
        }
    }
}
