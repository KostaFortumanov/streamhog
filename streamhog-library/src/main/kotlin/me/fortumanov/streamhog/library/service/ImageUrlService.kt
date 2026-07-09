package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.Library
import me.fortumanov.streamhog.library.repository.ImageRepository
import org.springframework.stereotype.Service

@Service
class ImageUrlService(private val imageRepository: ImageRepository) {

    fun movieImageUrl(movieId: Long, imageId: Long): String {
        val image = findImage(imageId)
        return "/api/image/movie/${movieId}/${image.type.name.lowercase()}?tag=${image.tag()}"
    }

    fun tvShowImageUrl(tvShowId: Long, imageId: Long): String {
        val image = findImage(imageId)
        return "/api/image/tv/${tvShowId}/${image.type.name.lowercase()}?tag=${image.tag()}"
    }

    fun seasonImageUrl(seasonId: Long, image: Image?): String? = image?.let {
        "/api/image/season/$seasonId?tag=${image.tag()}"
    }

    fun episodeImageUrl(episodeId: Long, imageId: Long): String {
        val image = findImage(imageId)
        return "/api/image/episode/${episodeId}?tag=${image.tag()}"
    }

    fun personImageUrl(personId: Long, imageId: Long): String {
        val image = findImage(imageId)
        return "/api/image/person/${personId}?tag=${image.tag()}"
    }

    fun libraryImageUrl(library: Library): String? = library.image?.let {
        "/api/image/library/${library.id}?tag=${it.tag()}"
    }

    private fun findImage(imageId: Long): Image = imageRepository.findCachedById(imageId)
        ?: throw RuntimeException("Image with id $imageId not found")
}
