package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbCredits(
    val cast: List<TmdbCast>,
    val crew: List<TmdbCrew>,
)
