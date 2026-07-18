package me.fortumanov.streamhog.commons.util

import java.util.*

object LanguageCodes {

    private val bibliographicByTerminological = mapOf(
        "sqi" to "alb", "hye" to "arm", "eus" to "baq", "bod" to "tib", "mya" to "bur", "ces" to "cze", "zho" to "chi",
        "cym" to "wel", "deu" to "ger", "nld" to "dut", "ell" to "gre", "eus" to "baq", "fas" to "per", "fra" to "fre",
        "kat" to "geo", "isl" to "ice", "mkd" to "mac", "mri" to "mao", "msa" to "may", "ron" to "rum", "slk" to "slo"
    )

    private val bibliographicLocaleMap = Locale.getISOLanguages().flatMap { code ->
        val terminological = Locale.of(code).isO3Language
        val bibliographic = bibliographicByTerminological[terminological] ?: terminological

        listOf(
            code to bibliographic,
            terminological to bibliographic,
            bibliographic to bibliographic,
        )
    }.toMap()

    fun isO3Language(code: String): String? = bibliographicLocaleMap[code.lowercase()]

    fun displayLanguage(code: String): String? = Locale.of(isO3Language(code) ?: code).displayLanguage
}
