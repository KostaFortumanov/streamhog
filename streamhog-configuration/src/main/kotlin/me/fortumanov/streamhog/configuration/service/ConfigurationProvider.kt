package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.domain.ConfigKey
import org.springframework.stereotype.Service

@Service
internal class ConfigurationProvider(private val store: ConfigurationStore) {

    private val logger = loggerFor<ConfigurationProvider>()

    fun getString(key: ConfigKey): String = resolve(key, store.value(key.key)) { it }

    fun getInt(key: ConfigKey): Int = resolve(key, store.value(key.key), String::toInt)

    fun getLong(key: ConfigKey): Long = resolve(key, store.value(key.key), String::toLong)

    fun getDouble(key: ConfigKey): Double = resolve(key, store.value(key.key), String::toDouble)

    fun getBoolean(key: ConfigKey): Boolean = resolve(key, store.value(key.key), ConfigValues::toBoolean)

    fun getList(key: ConfigKey): List<String> = resolve(key, store.value(key.key), ConfigValues::toList)

    final inline fun <reified E : Enum<E>> getEnum(key: ConfigKey): E = enumValueOf(getString(key))

    fun getString(userId: Long, key: ConfigKey): String = resolve(key, store.userValue(userId, key.key)) { it }

    fun getInt(userId: Long, key: ConfigKey): Int = resolve(key, store.userValue(userId, key.key), String::toInt)

    fun getBoolean(userId: Long, key: ConfigKey): Boolean =
        resolve(key, store.userValue(userId, key.key), ConfigValues::toBoolean)

    final inline fun <reified E : Enum<E>> getEnum(userId: Long, key: ConfigKey): E =
        enumValueOf(getString(userId, key))

    private fun <T> resolve(key: ConfigKey, value: String?, parse: (String) -> T): T = value?.let {
        runCatching { parse(it) }.getOrElse { e ->
            logger.warn("Invalid value [{}] for [{}], using default", it, key.key, e)
            null
        }
    } ?: parse(key.default)
}
