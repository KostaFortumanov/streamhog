package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.external.*

interface VideoMetadataProvider {

    fun identifyMovie(title: String, year: String?, externalIds: ExternalIds): ExternalMovie?

    fun identifyTvShow(title: String, year: String?, externalIds: ExternalIds): ExternalTvShow?

    fun findTvSeasonDetails(externalIds: ExternalIds, seasonNumber: Int): ExternalSeason?

    fun findTvEpisodeDetails(externalIds: ExternalIds, seasonNumber: Int, episodeNumber: Int): ExternalEpisode?

    fun findPersonDetails(externalIds: ExternalIds): ExternalPersonDetails?
}
