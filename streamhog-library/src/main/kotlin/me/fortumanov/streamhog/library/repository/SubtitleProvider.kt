package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.external.DownloadedSubtitle
import me.fortumanov.streamhog.library.domain.external.ExternalSubtitle
import me.fortumanov.streamhog.library.domain.external.SubtitleSearchQuery

interface SubtitleProvider {

    val name: String

    fun isConfigured(): Boolean

    fun search(query: SubtitleSearchQuery): List<ExternalSubtitle>

    fun download(fileId: String): DownloadedSubtitle?
}
