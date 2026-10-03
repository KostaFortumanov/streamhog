package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.domain.*
import me.fortumanov.streamhog.configuration.domain.api.SettingOptionResponse
import me.fortumanov.streamhog.configuration.domain.api.SettingResponse
import me.fortumanov.streamhog.configuration.domain.api.SettingsGroupResponse
import org.springframework.stereotype.Service

@Service
class SettingsService internal constructor(private val store: ConfigurationStore) {

    private val logger = loggerFor<SettingsService>()

    private val serverKeys = ConfigKeys.groups.flatMap { it.keys }.associateBy { it.key }
    private val userKeys = UserConfigKeys.groups.flatMap { it.keys }.associateBy { it.key }

    fun findServerSettings(): List<SettingsGroupResponse> = toResponse(ConfigKeys.groups, store.values())

    fun findUserSettings(userId: Long): List<SettingsGroupResponse> =
        toResponse(UserConfigKeys.groups, store.userValues(userId))

    fun saveServerSettings(values: Map<String, String?>) {
        logger.info("Saving server settings {}", values.keys)
        store.save(normalize(serverKeys, values))
    }

    fun saveUserSettings(userId: Long, values: Map<String, String?>) {
        store.saveUser(userId, normalize(userKeys, values))
    }

    private fun normalize(keys: Map<String, ConfigKey>, values: Map<String, String?>): Map<String, String?> =
        values
            .mapValues { (key, value) ->
                val configKey = keys[key] ?: throw IllegalArgumentException("Unknown setting [$key]")
                value?.let { ConfigValues.normalize(configKey, it) }
                    ?.takeIf { it != normalizedDefault(configKey) }
            }
            .filter { (key, value) -> !(keys.getValue(key).type == ConfigType.PASSWORD && value == MASK) }

    private fun normalizedDefault(key: ConfigKey): String =
        if (key.default.isEmpty()) key.default else ConfigValues.normalize(key, key.default)

    private fun toResponse(groups: List<ConfigGroup>, values: Map<String, String>) = groups.map { group ->
        SettingsGroupResponse(
            name = group.name,
            label = group.label,
            settings = group.keys.map { key ->
                val value = values[key.key]
                SettingResponse(
                    key = key.key,
                    type = key.type,
                    label = key.label,
                    description = key.description,
                    value = if (key.type == ConfigType.PASSWORD && !value.isNullOrEmpty()) MASK else value
                        ?: key.default,
                    defaultValue = key.default,
                    options = key.options.map { SettingOptionResponse(it.value, it.label) },
                    isDefault = value == null,
                    min = key.min,
                    max = key.max,
                )
            },
        )
    }

    companion object {

        const val MASK = "******"
    }
}
