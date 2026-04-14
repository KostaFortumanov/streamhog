package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.domain.LibraryType
import me.fortumanov.streamhog.library.repository.LibraryRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import kotlin.random.Random

@Service
class LibraryService(
    private val repository: LibraryRepository,
) {

    fun findAllLibraries(): List<Library> = repository.findAll()

    fun findLibraryById(id: Long): Library? = repository.findByIdOrNull(id)

    @Transactional
    fun updateThumbnailAndDateRefreshed(library: Library) {
        // TODO config days
        val shouldUpdateImage = library.image == null
                || library.dateLastRefreshed?.isBefore(LocalDateTime.now().minusDays(7)) ?: true

        val image = if (shouldUpdateImage) {
            when (library.type) {
                LibraryType.MOVIES -> findRandomImage(
                    library = library,
                    count = repository::countMovieBackdropImagesForLibrary,
                    findImage = repository::findMovieBackdropsForLibrary,
                )

                LibraryType.TV_SHOWS -> findRandomImage(
                    library = library,
                    count = repository::countTvShowBackdropImagesForLibrary,
                    findImage = repository::findTvShowBackdropsForLibrary,
                )
            }
        } else {
            library.image
        }

        repository.updateThumbnailAndDateRefreshed(image, library.id)
    }

    private fun findRandomImage(
        library: Library,
        count: (Long) -> Int,
        findImage: (Long, PageRequest) -> List<Image>,
    ): Image? {
        val count = count(library.id)
        return if (count > 0) {
            val randomOffset = Random.nextInt(1, count + 1)
            findImage(library.id, PageRequest.of(randomOffset, 1)).firstOrNull()
        } else {
            null
        }
    }
}
