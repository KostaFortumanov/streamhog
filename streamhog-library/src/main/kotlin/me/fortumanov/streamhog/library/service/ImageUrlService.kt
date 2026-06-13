package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.repository.ImageRepository
import org.springframework.data.repository.findByIdOrNull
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

    private fun findImage(imageId: Long): Image = imageRepository.findByIdOrNull(imageId)
        ?: throw RuntimeException("Image with id $imageId not found")
}
