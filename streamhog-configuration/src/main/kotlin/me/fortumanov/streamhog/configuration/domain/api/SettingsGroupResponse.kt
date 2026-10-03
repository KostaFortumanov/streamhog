package me.fortumanov.streamhog.configuration.domain.api

data class SettingsGroupResponse(
    val name: String,
    val label: String,
    val settings: List<SettingResponse>,
)
