package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.repository.MovieExternalRatingRepository
import me.fortumanov.streamhog.library.repository.MovieGenreRepository
import me.fortumanov.streamhog.library.repository.MoviePersonRepository
import me.fortumanov.streamhog.library.repository.MovieRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MovieService(
    private val repository: MovieRepository,
    private val movieGenreRepository: MovieGenreRepository,
    private val movieExternalRatingRepository: MovieExternalRatingRepository,
    private val moviePersonRepository: MoviePersonRepository,
) {

    fun findMovieById(id: Long): Movie? = repository.findByIdOrNull(id)

    fun findMovieByMediaItemId(mediaItemId: Long): Movie? = repository.findMovieByMediaItemId(mediaItemId)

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

    fun findGenreNamesByMovieId(movieId: Long): List<String> =
        movieGenreRepository.findGenreNamesByMovieId(movieId)

    fun findExternalRatingsByMovieId(movieId: Long): List<MovieExternalRating> =
        movieExternalRatingRepository.findByMovieId(movieId)

    fun findMoviePeopleByMovieId(movieId: Long): List<MoviePerson> =
        moviePersonRepository.findByMovieId(movieId)
}
