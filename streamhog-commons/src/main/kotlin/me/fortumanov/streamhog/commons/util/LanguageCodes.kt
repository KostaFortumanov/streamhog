package me.fortumanov.streamhog.commons.util

import java.util.*

object LanguageCodes {

    private val bibliographicByTerminological = mapOf(
        "sqi" to "alb", "hye" to "arm", "eus" to "baq", "bod" to "tib", "mya" to "bur", "ces" to "cze", "zho" to "chi",
        "cym" to "wel", "deu" to "ger", "nld" to "dut", "ell" to "gre", "fas" to "per", "fra" to "fre", "kat" to "geo",
        "isl" to "ice", "mkd" to "mac", "mri" to "mao", "msa" to "may", "ron" to "rum", "slk" to "slo"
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

    private val twoLetterByBibliographic = Locale.getISOLanguages()
        .associateBy { bibliographicLocaleMap.getValue(it) }

    fun isO3Language(code: String): String? = bibliographicLocaleMap[code.lowercase()]

    fun isO1Language(code: String): String? =
        isO3Language(code.substringBefore('-'))?.let { twoLetterByBibliographic[it] }

    fun displayLanguage(code: String): String? = Locale.of(isO3Language(code) ?: code).displayLanguage
}
