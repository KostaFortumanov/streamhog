package me.fortumanov.streamhog.library

import me.fortumanov.streamhog.library.domain.ExternalTvShow

interface VideoMetadataProvider {

    fun identifyTvShow(title: String, year: String?, providerId: String?): ExternalTvShow?
}
