package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.domain.external.ExternalPerson
import me.fortumanov.streamhog.library.domain.external.ExternalRating
import me.fortumanov.streamhog.library.repository.*
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TvShowMetadataService(
    private val commonExternalMetadataImportService: CommonExternalMetadataImportService,
    private val tvShowGenreRepository: TvShowGenreRepository,
    private val tvShowKeywordRepository: TvShowKeywordRepository,
    private val tvShowPersonRepository: TvShowPersonRepository,
    private val tvShowExternalRatingRepository: TvShowExternalRatingRepository,
    private val episodeExternalRatingRepository: EpisodeExternalRatingRepository,
    private val episodePersonRepository: EpisodePersonRepository,
) {

    @Transactional
    fun importTvShowRelatedItems(
        tvShow: TvShow,
        externalGenres: List<String>,
        externalKeywords: List<String>,
        externalPeople: List<ExternalPerson>,
        externalRatings: List<ExternalRating>,
    ) {
        val genres = commonExternalMetadataImportService.findOrCreateGenres(externalGenres)
        tvShowGenreRepository.saveAll(genres.map { TvShowGenre(id = 0L, tvShow = tvShow, genre = it) })

        val keywords = commonExternalMetadataImportService.findOrCreateKeywords(externalKeywords)
        tvShowKeywordRepository.saveAll(keywords.map { TvShowKeyword(id = 0L, tvShow = tvShow, keyword = it) })

        tvShowExternalRatingRepository.saveAll(externalRatings.map {
            TvShowExternalRating(id = 0L, rating = it.rating, type = it.ratingType, tvShow = tvShow)
        })

        tvShowPersonRepository.saveAll(
            commonExternalMetadataImportService.findOrCreatePeople(externalPeople).map { [externalPerson, person] ->
                TvShowPerson(
                    id = 0L,
                    tvShow = tvShow,
                    person = person,
                    role = externalPerson.character ?: externalPerson.role,
                    sort = externalPerson.order,
                )
            }
        )
    }

    @Transactional
    fun replaceTvShowRelatedItems(
        tvShow: TvShow,
        externalGenres: List<String>,
        externalKeywords: List<String>,
        externalPeople: List<ExternalPerson>,
        externalRatings: List<ExternalRating>,
    ) {
        tvShowGenreRepository.deleteByTvShowId(tvShow.id)
        tvShowKeywordRepository.deleteByTvShowId(tvShow.id)
        tvShowPersonRepository.deleteByTvShowId(tvShow.id)
        tvShowExternalRatingRepository.deleteByTvShowId(tvShow.id)
        importTvShowRelatedItems(tvShow, externalGenres, externalKeywords, externalPeople, externalRatings)
    }

    @Transactional
    fun importEpisodeRelatedItems(
        episode: Episode,
        externalPeople: List<ExternalPerson>,
        externalRatings: List<ExternalRating>,
    ) {
        episodeExternalRatingRepository.saveAll(externalRatings.map {
            EpisodeExternalRating(id = 0L, rating = it.rating, type = it.ratingType, episode = episode)
        })

        episodePersonRepository.saveAll(
            commonExternalMetadataImportService.findOrCreatePeople(externalPeople)
                .distinctBy { [externalPerson, person] ->
                    person.id to (externalPerson.character ?: externalPerson.role)
                }
                .map { [externalPerson, person] ->
                    EpisodePerson(
                        id = 0L,
                        episode = episode,
                        person = person,
                        role = externalPerson.character ?: externalPerson.role,
                        episodePersonType = externalPerson.episodePersonType,
                        sort = externalPerson.order,
                    )
                }
        )
    }

    @Transactional
    fun replaceEpisodeRelatedItems(
        episode: Episode,
        externalPeople: List<ExternalPerson>,
        externalRatings: List<ExternalRating>,
    ) {
        episodePersonRepository.deleteByEpisodeId(episode.id)
        episodeExternalRatingRepository.deleteByEpisodeId(episode.id)
        importEpisodeRelatedItems(episode, externalPeople, externalRatings)
    }
}
