package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.api.PersonDetailsResponse
import me.fortumanov.streamhog.library.domain.api.PersonTvShowEpisodesResponse
import me.fortumanov.streamhog.library.service.LibraryAccessService
import me.fortumanov.streamhog.library.service.PeopleService
import me.fortumanov.streamhog.library.service.TvShowService
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "people")
@RequestMapping("/api/people")
class PeopleController(
    private val peopleService: PeopleService,
    private val tvShowService: TvShowService,
    private val userService: StreamhogUserService,
    private val libraryAccessService: LibraryAccessService,
) {

    @GetMapping("/{personId}")
    fun getPersonDetails(@PathVariable personId: Long, authentication: Authentication): PersonDetailsResponse =
        peopleService.findPersonDetails(personId, currentUser(authentication))
            ?: throw NotFoundException("Person with id [$personId] not found")

    @GetMapping("/{personId}/tv/{tvShowId}")
    fun getPersonTvShowEpisodes(
        @PathVariable personId: Long,
        @PathVariable tvShowId: Long,
        authentication: Authentication,
    ): PersonTvShowEpisodesResponse {
        val user = currentUser(authentication)
        val person = peopleService.findPersonById(personId)
            ?: throw NotFoundException("Person with id [$personId] not found")
        val tvShow = tvShowService.findTvShowById(tvShowId)
            ?.takeIf { libraryAccessService.canAccessTvShow(user, it.id) }
            ?: throw NotFoundException("Tv show with id $tvShowId not found")

        return peopleService.findPersonTvShowEpisodes(person, tvShow, user)
    }

    private fun currentUser(authentication: Authentication) =
        userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
}
