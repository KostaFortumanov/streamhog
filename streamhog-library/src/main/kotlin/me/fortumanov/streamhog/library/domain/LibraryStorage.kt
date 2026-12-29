package me.fortumanov.streamhog.library.domain

data class LibraryStorage(
    val libraryId: Long,
    val title: String,
    val fileCount: Long,
    val sizeBytes: Long,
)
