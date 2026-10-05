package me.fortumanov.streamhog.library.domain.api

import java.time.LocalDate

data class SubtitleCandidateResponse(
    val fileId: String,
    val source: String,
    val language: String?,
    val displayLanguage: String?,
    val release: String?,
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
