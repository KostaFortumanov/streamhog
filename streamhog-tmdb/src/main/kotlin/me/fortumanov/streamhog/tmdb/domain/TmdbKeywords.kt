package me.fortumanov.streamhog.tmdb.domain

data class TmdbKeywords(val keywords: List<TmdbKeyword>)

data class TmdbKeyword(val id: Int, val name: String)
