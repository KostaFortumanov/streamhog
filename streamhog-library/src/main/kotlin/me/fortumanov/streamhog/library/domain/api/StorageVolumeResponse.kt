package me.fortumanov.streamhog.library.domain.api

data class StorageVolumeResponse(
    val mountPoint: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val paths: List<String>,
)
