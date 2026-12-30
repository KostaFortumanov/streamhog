package me.fortumanov.streamhog.library.service

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.string.shouldContain
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.LibraryType
import me.fortumanov.streamhog.library.repository.LibraryRepository
import org.mockito.Mockito.*
import java.nio.file.Files
import kotlin.io.path.absolutePathString
import kotlin.io.path.createDirectories

class LibraryServiceTest : FunSpec({

    val tempDir = Files.createTempDirectory("library-service-test")
    val media = tempDir.resolve("media").createDirectories()
    val series = media.resolve("Series").createDirectories()
    val other = tempDir.resolve("other").createDirectories()

    val moviesLibrary = Library(
        id = 1,
        title = "Movies",
        slug = "movies",
        type = LibraryType.MOVIES,
        sort = 0,
        paths = listOf(media.absolutePathString()),
        image = null,
        dateLastRefreshed = null,
    )

    fun service(): LibraryService {
        val repository = mock<LibraryRepository>()
        `when`(repository.findAll()).thenReturn(listOf(moviesLibrary))
        `when`(repository.save(any(Library::class.java))).thenAnswer { it.getArgument(0) }
        return LibraryService(repository, mock(), mock(), mock(), mock(), mock(), mock(), mock(), mock())
    }

    test("rejects a tv show library inside a movie library") {
        shouldThrow<IllegalArgumentException> {
            service().createLibrary("Series", LibraryType.TV_SHOWS, listOf(series.absolutePathString()))
        }.message shouldContain "[Movies]"
    }

    test("rejects a tv show library containing a movie library") {
        shouldThrow<IllegalArgumentException> {
            service().createLibrary("Everything", LibraryType.TV_SHOWS, listOf(tempDir.absolutePathString()))
        }
    }

    test("allows libraries of the same type to share folders") {
        service().createLibrary("More movies", LibraryType.MOVIES, listOf(series.absolutePathString()))
    }

    test("allows a library of the other type in a separate folder") {
        service().createLibrary("Series", LibraryType.TV_SHOWS, listOf(other.absolutePathString()))
    }

    test("checks the library itself only against other libraries") {
        service().updateLibrary(moviesLibrary, "Movies", listOf(series.absolutePathString()))
    }
})
