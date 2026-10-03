package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKey
import me.fortumanov.streamhog.configuration.domain.ConfigType
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

object ConfigValues {

    private val objectMapper = ObjectMapper()
    private val colorRegex = Regex("^#[0-9a-fA-F]{6}$")

    fun toList(value: String): List<String> = objectMapper.readValue(value)

    fun fromList(values: List<String>): String = objectMapper.writeValueAsString(values)

    fun toBoolean(value: String): Boolean = when (value) {
        "true" -> true
        "false" -> false
        else -> throw IllegalArgumentException("[$value] is not a boolean")
    }

    fun normalize(key: ConfigKey, value: String): String = runCatching {
        when (key.type) {
            ConfigType.TEXT, ConfigType.PASSWORD -> value
            ConfigType.INTEGER -> value.trim().toInt().also { requireInBounds(key, it.toDouble()) }.toString()
            ConfigType.LONG -> value.trim().toLong().also { requireInBounds(key, it.toDouble()) }.toString()
            ConfigType.DOUBLE -> value.trim().toDouble().also { require(it.isFinite()); requireInBounds(key, it) }.toString()
            ConfigType.BOOLEAN -> toBoolean(value.trim()).toString()
            ConfigType.ENUM -> value.trim().also { require(key.options.any { option -> option.value == it }) }
            ConfigType.LIST -> fromList(toList(value))
            ConfigType.COLOR -> value.trim().lowercase().also { require(colorRegex.matches(it)) }
            ConfigType.ORDER -> toList(value).also { order ->
                require(order.size == key.options.size && order.toSet() == key.options.map { it.value }.toSet())
            }.let(::fromList)
        }
    }.getOrElse {
        throw IllegalArgumentException(
            listOfNotNull(
                "Invalid value [$value] for [${key.label}] of type ${key.type}",
                key.min?.let { "min $it" },
                key.max?.let { "max $it" },
            ).joinToString(", ")
        )
    }

    private fun requireInBounds(key: ConfigKey, value: Double) {
        require(key.min == null || value >= key.min)
        require(key.max == null || value <= key.max)
    }
}
