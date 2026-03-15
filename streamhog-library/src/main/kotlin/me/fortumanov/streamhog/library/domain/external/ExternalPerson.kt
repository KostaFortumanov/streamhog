package me.fortumanov.streamhog.library.domain.external

data class ExternalPerson(
    val name: String,
    val role: String,
    val imageUrl: String? = null,
    val character: String? = null,
)
