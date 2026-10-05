package me.fortumanov.streamhog.responses

import me.fortumanov.streamhog.configuration.domain.api.SettingOptionResponse

data class SubtitleLanguagesResponse(
    val languages: List<SettingOptionResponse>,
    val preferredLanguage: String?,
)
