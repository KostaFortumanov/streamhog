package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.external.ExternalEpisode
import me.fortumanov.streamhog.library.domain.external.ExternalMovie
import me.fortumanov.streamhog.library.domain.external.ExternalSeason
import me.fortumanov.streamhog.library.domain.external.ExternalTvShow

interface VideoMetadataProvider {

    fun identifyMovie(title: String, year: String?, providerId: String?): ExternalMovie?

    fun identifyTvShow(title: String, year: String?, providerId: String?): ExternalTvShow?

    fun findTvSeasonDetails(providerId: String, seasonNumber: Int): ExternalSeason?

    fun findTvEpisodeDetails(providerId: String, seasonNumber: Int, episodeNumber: Int): ExternalEpisode?
}
