package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.LibraryType
import java.nio.file.Path

internal data class WatchedDirectory(
    val libraryId: Long,
    val libraryType: LibraryType,
    val libraryRoot: Path,
    val depth: Int,
)
