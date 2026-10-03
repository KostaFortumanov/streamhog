package me.fortumanov.streamhog.library.domain.api

data class DirectoryListingResponse(
    val path: String?,
    val parent: String?,
    val directories: List<DirectoryResponse>,
)
