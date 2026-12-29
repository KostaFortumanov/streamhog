package me.fortumanov.streamhog.library.domain.api

data class LibraryStorageResponse(
    val libraryId: Long,
    val title: String,
    val fileCount: Long,
    val sizeBytes: Long,
)
