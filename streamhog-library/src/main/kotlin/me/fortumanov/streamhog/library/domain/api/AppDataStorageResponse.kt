package me.fortumanov.streamhog.library.domain.api

data class AppDataStorageResponse(
    val name: String,
    val path: String,
    val sizeBytes: Long,
)
