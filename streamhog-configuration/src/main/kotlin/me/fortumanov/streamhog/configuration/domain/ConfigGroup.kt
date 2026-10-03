package me.fortumanov.streamhog.configuration.domain

import me.fortumanov.streamhog.configuration.service.ConfigValues

abstract class ConfigGroup(val name: String, val label: String) {

    private val registeredKeys = mutableListOf<ConfigKey>()

    val keys: List<ConfigKey>
        get() = registeredKeys

    protected fun key(
        name: String,
        type: ConfigType,
        default: String,
        label: String,
        description: String? = null,
        options: List<ConfigOption> = emptyList(),
        min: Long? = null,
        max: Long? = null,
    ): ConfigKey = ConfigKey(
        key = "${this.name}.$name",
        type = type,
        default = default,
        label = label,
        description = description,
        options = options,
        min = min,
        max = max,
    ).also { registeredKeys += it }

    protected inline fun <reified E : Enum<E>> enumKey(
        name: String,
        default: E,
        label: String,
        description: String? = null,
    ): ConfigKey = key(
        name, ConfigType.ENUM, default.name, label, description,
        enumValues<E>().map { ConfigOption(it.name, optionLabel(it.name)) },
    )

    protected fun orderKey(
        name: String,
        options: List<ConfigOption>,
        label: String,
        description: String? = null,
    ): ConfigKey =
        key(name, ConfigType.ORDER, ConfigValues.fromList(options.map { it.value }), label, description, options)

    companion object {

        private val ACRONYMS = setOf("VAAPI", "TMDB", "OMDB")

        fun optionLabel(value: String): String = when (value) {
            in ACRONYMS -> value
            else -> value.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }
}
