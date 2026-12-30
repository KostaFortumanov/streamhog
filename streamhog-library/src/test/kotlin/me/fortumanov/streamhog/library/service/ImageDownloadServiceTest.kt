package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import me.fortumanov.streamhog.configuration.service.LibraryConfiguration
import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.Movie
import me.fortumanov.streamhog.library.event.EpisodeSavedEvent
import me.fortumanov.streamhog.library.event.MovieSavedEvent
import me.fortumanov.streamhog.library.repository.ImageRepository
import org.mockito.Mockito.*
import java.nio.file.Files

class ImageDownloadServiceTest : FunSpec({

    val poster = Image(id = 5L, path = "/poster.jpg", type = ImageType.POSTER, width = 1, height = 1)
    val movie = Movie(
        id = 7L,
        title = "Holiday",
        sortTitle = "holiday",
        originalTitle = null,
        overview = null,
        parentalRating = null,
        releaseDate = null,
        runtime = null,
        language = null,
        mediaItem = PlaybackFixtures.mediaItem(),
        externalIds = emptyMap(),
    )
    val episode = MetadataFixtures.episode("/tv/Show/S01E01.mkv", number = 1)

    class Fixture(enabled: Boolean) {
        val saved = mutableListOf<Image>()
        val movieService = mock<MovieService>()
        val tvShowService = mock<TvShowService>()
        val frames = mock<FrameExtractionService>()
        val directory = Files.createTempDirectory("images-test")
        val service: ImageDownloadService

        init {
            val configuration = mock<LibraryConfiguration>()
            `when`(configuration.metadataDirectory).thenReturn(directory)
            `when`(configuration.extractThumbnails).thenReturn(enabled)
            val repository = mock(ImageRepository::class.java) { call ->
                if (call.method.name == "save") call.getArgument<Image>(0).also(saved::add) else null
            }
            service = ImageDownloadService(configuration, repository, tvShowService, movieService, mock(), frames)
        }
    }

    fun withFixture(enabled: Boolean = true, block: Fixture.() -> Unit) = Fixture(enabled).run {
        try {
            block()
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    test("should extract only the missing movie images") {
        withFixture {
            val current = movie.copy(poster = poster)
            `when`(movieService.findMovieById(movie.id)).thenReturn(current)
            `when`(frames.extractFrame(movie.mediaItem)).thenReturn(byteArrayOf(1))

            service.onMovieSaved(MovieSavedEvent(movie, null))

            saved.map { it.type }.shouldContainExactly(ImageType.BACKDROP, ImageType.THUMBNAIL)
            verify(movieService).updateMovieImages(current, saved)
        }
    }

    test("should extract a missing episode image") {
        withFixture {
            `when`(tvShowService.findEpisodeById(episode.id)).thenReturn(episode)
            `when`(frames.extractFrame(episode.mediaItem)).thenReturn(byteArrayOf(1))

            service.onEpisodeSaved(EpisodeSavedEvent(episode, null))

            verify(tvShowService).updateEpisodeImage(episode, saved.single())
        }
    }

    test("should keep an existing episode image") {
        withFixture {
            `when`(tvShowService.findEpisodeById(episode.id)).thenReturn(episode.copy(image = poster))

            service.onEpisodeSaved(EpisodeSavedEvent(episode, null))

            verifyNoInteractions(frames)
        }
    }

    test("should not save anything when the extraction fails") {
        withFixture {
            `when`(tvShowService.findEpisodeById(episode.id)).thenReturn(episode)

            service.onEpisodeSaved(EpisodeSavedEvent(episode, null))

            saved.shouldBeEmpty()
        }
    }

    test("should not extract images when disabled") {
        withFixture(enabled = false) {
            service.onMovieSaved(MovieSavedEvent(movie, null))
            service.onEpisodeSaved(EpisodeSavedEvent(episode, null))

            verifyNoInteractions(frames)
        }
    }
})
