package me.fortumanov.streamhog.library.domain.api

data class StorageResponse(
    val volumes: List<StorageVolumeResponse>,
    val libraries: List<LibraryStorageResponse>,
    val appData: List<AppDataStorageResponse>,
    val unavailablePaths: List<String>,
)
