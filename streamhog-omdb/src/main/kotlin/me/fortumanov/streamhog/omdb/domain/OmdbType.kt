package me.fortumanov.streamhog.omdb.domain

enum class OmdbType(val value: String) {
    MOVIE("movie"),
    SERIES("series"),
    EPISODE("episode"),
}