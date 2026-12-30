package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.LibraryType
import me.fortumanov.streamhog.library.domain.Person
import me.fortumanov.streamhog.library.domain.TvShow
import me.fortumanov.streamhog.library.domain.api.PersonCreditResponse
import me.fortumanov.streamhog.library.domain.api.PersonDetailsResponse
import me.fortumanov.streamhog.library.domain.api.PersonLibraryItemResponse
import me.fortumanov.streamhog.library.domain.api.PersonTvShowEpisodesResponse
import me.fortumanov.streamhog.library.repository.EpisodePersonRepository
import me.fortumanov.streamhog.library.repository.MoviePersonRepository
import me.fortumanov.streamhog.library.repository.PersonRepository
import me.fortumanov.streamhog.library.repository.TvShowPersonRepository
import me.fortumanov.streamhog.security.domain.StreamhogUser
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PeopleService(
    private val repository: PersonRepository,
    private val moviePersonRepository: MoviePersonRepository,
    private val tvShowPersonRepository: TvShowPersonRepository,
    private val episodePersonRepository: EpisodePersonRepository,
    private val libraryService: LibraryService,
    private val commonExternalMetadataImportService: CommonExternalMetadataImportService,
    private val imageUrlService: ImageUrlService,
    private val tvShowService: TvShowService,
) {

    fun findPersonById(id: Long): Person? = repository.findByIdOrNull(id)

    @Transactional
    fun findPersonDetails(
        id: Long,
        user: StreamhogUser,
    ): PersonDetailsResponse? = repository.findByIdOrNull(id)?.let {
        commonExternalMetadataImportService.fetchExternalPersonDetailsIfMissing(it)
    }?.let { person ->
        val moviePeople = moviePersonRepository.findByPersonId(person.id)
            .sortedByDescending { it.sort }
            .associateBy { it.movie.id }
        val movies = libraryService.findLibraryItemsByTypeAndIds(
            type = LibraryType.MOVIES,
            ids = moviePeople.keys,
            userId = user.id
        ).mapNotNull { libraryItem ->
            moviePeople[libraryItem.id]?.let { PersonLibraryItemResponse(libraryItem, it.role) }
        }

        val tvPeople = tvShowPersonRepository.findByPersonId(person.id)
            .sortedByDescending { it.sort }
            .associateBy { it.tvShow.id }
        val tvShows = libraryService.findLibraryItemsByTypeAndIds(
            type = LibraryType.TV_SHOWS,
            ids = tvPeople.keys,
            userId = user.id
        ).mapNotNull { libraryItem ->
            tvPeople[libraryItem.id]?.let { PersonLibraryItemResponse(libraryItem, it.role) }
        }

        val movieCredits = movies.map(::mapToPersonCreditResponse)
        val episodeCredits = episodePersonRepository.findTvCreditsByPerson(person.id, user.id)
        val episodeTvShowIds = episodeCredits.map { it.id }.toSet()
        val tvShowCredits = tvShows
            .filter { it.libraryItem.id !in episodeTvShowIds }
            .map(::mapToPersonCreditResponse)

        with(person) {
            PersonDetailsResponse(
                id = id,
                name = name,
                overview = overview,
                birthday = birthday,
                deathday = deathday,
                birthplace = birthplace,
                imageUrl = image?.id?.let { imageUrlService.personImageUrl(id, it) },
                movies = movies,
                tvShows = tvShows,
                credits = (movieCredits + episodeCredits + tvShowCredits).sortedByDescending { it.year },
            )
        }
    }

    fun findPersonTvShowEpisodes(
        person: Person,
        tvShow: TvShow,
        user: StreamhogUser,
    ): PersonTvShowEpisodesResponse = PersonTvShowEpisodesResponse(
        personId = person.id,
        personName = person.name,
        tvShowId = tvShow.id,
        tvShowTitle = tvShow.title,
        episodes = tvShowService.findPersonEpisodes(tvShow, person.id, user.id),
    )

    private fun mapToPersonCreditResponse(
        personLibraryItemResponse: PersonLibraryItemResponse,
    ): PersonCreditResponse = with(personLibraryItemResponse.libraryItem) {
        PersonCreditResponse(
            id = if (libraryType == LibraryType.MOVIES && playMediaItemId != null) playMediaItemId else id,
            title = title,
            libraryType = libraryType,
            year = year,
            role = personLibraryItemResponse.role,
            count = 0,
        )
    }
}
