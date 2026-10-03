package me.fortumanov.streamhog.configuration.domain.api

import me.fortumanov.streamhog.configuration.domain.ConfigType

data class SettingResponse(
    val key: String,
    val type: ConfigType,
    val label: String,
    val description: String?,
    val value: String,
    val defaultValue: String,
    val options: List<SettingOptionResponse>,
    val isDefault: Boolean,
    val min: Long?,
    val max: Long?,
)
