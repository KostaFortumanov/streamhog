package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.Genre
import me.fortumanov.streamhog.library.domain.Keyword
import me.fortumanov.streamhog.library.domain.Person
import me.fortumanov.streamhog.library.domain.external.ExternalPerson
import me.fortumanov.streamhog.library.domain.external.ExternalPersonDetails
import me.fortumanov.streamhog.library.event.PeopleSavedEvent
import me.fortumanov.streamhog.library.repository.GenreRepository
import me.fortumanov.streamhog.library.repository.KeywordRepository
import me.fortumanov.streamhog.library.repository.PersonRepository
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service

@Service
class CommonExternalMetadataImportService(
    private val genreRepository: GenreRepository,
    private val keywordRepository: KeywordRepository,
    private val personRepository: PersonRepository,
    private val videoMetadataProviders: List<VideoMetadataProvider>,
    private val eventPublisher: ApplicationEventPublisher,
) {

    fun findOrCreateGenres(externalGenres: List<String>?): List<Genre> = externalGenres?.let { genres ->
        val existing = genreRepository.findAllByNameIn(genres)
        val newGenres = genreRepository.saveAll(
            externalGenres.filter { genre ->
                existing.none { it.name.equals(genre, ignoreCase = true) }
            }.map { Genre(id = 0L, name = it) }.distinct()
        )

        existing + newGenres
    } ?: emptyList()

    fun findOrCreateKeywords(externalKeywords: List<String>?): List<Keyword> = externalKeywords?.let { keywords ->
        val existing = keywordRepository.findAllByNameIn(keywords)
        val newKeywords = keywordRepository.saveAll(
            externalKeywords.filter { keyword ->
                existing.none { it.name.equals(keyword, ignoreCase = true) }
            }.map { Keyword(id = 0L, name = it) }.distinct()
        )

        existing + newKeywords
    } ?: emptyList()

    fun findOrCreatePeople(externalPeople: List<ExternalPerson>): List<Pair<ExternalPerson, Person>> {
        val existing = personRepository.findAllByNameIn(externalPeople.map { it.name })
        val newPeople = personRepository.saveAll(
            externalPeople.filter { person ->
                existing.none { it.name.equals(person.name, ignoreCase = true) }
            }.distinctBy { it.name }.map {
                val externalPersonDetails: ExternalPersonDetails? = null
                // TODO fetch on demand?
//                videoMetadataProviders.firstNotNullOfOrNull { provider ->
//                    provider.findPersonDetails(it.externalIds)
//                }
                Person(
                    id = 0L,
                    name = it.name,
                    overview = externalPersonDetails?.overview,
                    birthday = externalPersonDetails?.birthday,
                    deathday = externalPersonDetails?.deathday,
                    birthplace = externalPersonDetails?.birthplace,
                    externalIds = externalPersonDetails?.externalIds ?: emptyMap(),
                )
            }
        ).also {
            eventPublisher.publishEvent(PeopleSavedEvent(it, externalPeople))
        }

        val peopleByName = (existing + newPeople).associateBy { it.name }
        return externalPeople.mapNotNull { externalPerson ->
            peopleByName[externalPerson.name]?.let { externalPerson to it }
        }
    }
}
