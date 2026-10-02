package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.external.ExternalPerson
import me.fortumanov.streamhog.library.domain.external.ExternalRating
import me.fortumanov.streamhog.library.repository.MovieExternalRatingRepository
import me.fortumanov.streamhog.library.repository.MovieGenreRepository
import me.fortumanov.streamhog.library.repository.MovieKeywordRepository
import me.fortumanov.streamhog.library.repository.MoviePersonRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MovieMetadataService(
    private val commonExternalMetadataImportService: CommonExternalMetadataImportService,
    private val movieGenreRepository: MovieGenreRepository,
    private val movieKeywordRepository: MovieKeywordRepository,
    private val movieExternalRatingRepository: MovieExternalRatingRepository,
    private val moviePersonRepository: MoviePersonRepository,
) {

    @Transactional
    fun importMovieRelatedItems(
        movie: Movie,
        externalGenres: List<String>,
        externalKeywords: List<String>,
        externalPeople: List<ExternalPerson>,
        externalRatings: List<ExternalRating>,
    ) {
        val genres = commonExternalMetadataImportService.findOrCreateGenres(externalGenres)
        movieGenreRepository.saveAll(genres.map { MovieGenre(id = 0L, movie = movie, genre = it) })

        val keywords = commonExternalMetadataImportService.findOrCreateKeywords(externalKeywords)
        movieKeywordRepository.saveAll(keywords.map { MovieKeyword(id = 0L, movie = movie, keyword = it) })

        movieExternalRatingRepository.saveAll(externalRatings.map {
            MovieExternalRating(id = 0L, rating = it.rating, type = it.ratingType, movie = movie)
        })

        moviePersonRepository.saveAll(
            commonExternalMetadataImportService.findOrCreatePeople(externalPeople).map { [externalPerson, person] ->
                MoviePerson(
                    id = 0L,
                    movie = movie,
                    person = person,
                    role = externalPerson.character ?: externalPerson.role,
                    sort = externalPerson.order,
                )
            }
        )
    }

    @Transactional
    fun replaceMovieRelatedItems(
        movie: Movie,
        externalGenres: List<String>,
        externalKeywords: List<String>,
        externalPeople: List<ExternalPerson>,
        externalRatings: List<ExternalRating>,
    ) {
        movieGenreRepository.deleteByMovieId(movie.id)
        movieKeywordRepository.deleteByMovieId(movie.id)
        moviePersonRepository.deleteByMovieId(movie.id)
        movieExternalRatingRepository.deleteByMovieId(movie.id)
        importMovieRelatedItems(movie, externalGenres, externalKeywords, externalPeople, externalRatings)
    }
}
