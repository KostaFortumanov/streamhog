package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.Image
import me.fortumanov.streamhog.library.domain.ImageType
import me.fortumanov.streamhog.library.domain.Movie
import me.fortumanov.streamhog.library.repository.MovieRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MovieService(private val repository: MovieRepository) {

    fun findMovieById(id: Long): Movie? = repository.findByIdOrNull(id)

    fun saveMovie(movie: Movie): Movie = repository.save(movie)

    @Transactional
    fun updateMovieImages(movie: Movie, images: List<Image>) {
        val imagesByType = images.associateBy { it.type }
        repository.updateImages(
            id = movie.id,
            poster = imagesByType[ImageType.POSTER],
            backdrop = imagesByType[ImageType.BACKDROP],
            thumbnail = imagesByType[ImageType.THUMBNAIL],
            logo = imagesByType[ImageType.LOGO],
        )
    }
}
