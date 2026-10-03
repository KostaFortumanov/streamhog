package me.fortumanov.streamhog.configuration.domain

import me.fortumanov.streamhog.commons.util.LanguageCodes
import java.util.*

object LanguageOptions {

    val languages: List<ConfigOption> = Locale.getISOLanguages()
        .mapNotNull { code ->
            LanguageCodes.isO3Language(code)
                ?.let { ConfigOption(it, Locale.of(code).getDisplayLanguage(Locale.ENGLISH)) }
        }
        .distinctBy { it.value }
        .sortedBy { it.label }
}
