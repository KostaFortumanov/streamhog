package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.api.DirectoryListingResponse
import me.fortumanov.streamhog.library.domain.api.DirectoryResponse
import org.springframework.stereotype.Service
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*

@Service
class FileSystemService {

    fun listDirectories(path: String?): DirectoryListingResponse = if (path.isNullOrBlank()) {
        DirectoryListingResponse(
            path = null,
            parent = null,
            directories = FileSystems.getDefault().rootDirectories.map {
                DirectoryResponse(name = it.absolutePathString(), path = it.absolutePathString())
            },
        )
    } else {
        val directory = Path.of(path).toAbsolutePath().normalize()
        require(directory.isDirectory() && directory.isReadable()) { "[$path] is not a readable directory" }

        val directories = Files.list(directory).use { children ->
            children
                .filter { it.isDirectory() && !runCatching { it.isHidden() }.getOrDefault(true) }
                .map { DirectoryResponse(name = it.name, path = it.absolutePathString()) }
                .toList()
        }.sortedBy { it.name.lowercase() }

        DirectoryListingResponse(
            path = directory.absolutePathString(),
            parent = directory.parent?.absolutePathString(),
            directories = directories,
        )
    }
}

