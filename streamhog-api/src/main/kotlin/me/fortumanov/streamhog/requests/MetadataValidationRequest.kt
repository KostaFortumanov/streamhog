package me.fortumanov.streamhog.requests

data class MetadataValidationRequest(
    val tmdbReadAccessToken: String? = null,
    val omdbApiKey: String? = null,
)
