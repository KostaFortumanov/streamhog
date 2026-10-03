package me.fortumanov.streamhog.configuration.domain

data class ConfigKey(
    val key: String,
    val type: ConfigType,
    val default: String,
    val label: String,
    val description: String? = null,
    val options: List<ConfigOption> = emptyList(),
    val min: Long? = null,
    val max: Long? = null,
)
