package me.fortumanov.streamhog.library.service

import java.nio.file.Path

internal data class ChangedLibraryEntry(
    val libraryId: Long,
    val libraryRoot: Path,
    val entry: Path,
)
