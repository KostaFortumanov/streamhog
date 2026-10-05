package me.fortumanov.streamhog.library.domain.external

import java.time.LocalDate

data class ExternalSubtitle(
    val fileId: String,
    val source: String,
    val language: String?,
    val release: String?,
    val fileName: String?,
    val hashMatch: Boolean,
    val hearingImpaired: Boolean,
    val forced: Boolean,
    val downloadCount: Int,
    val rating: Double?,
    val trusted: Boolean,
    val aiTranslated: Boolean,
    val machineTranslated: Boolean,
    val uploadDate: LocalDate?,
)
