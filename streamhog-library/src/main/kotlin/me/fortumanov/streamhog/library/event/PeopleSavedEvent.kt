package me.fortumanov.streamhog.library.event

import me.fortumanov.streamhog.library.domain.Person
import me.fortumanov.streamhog.library.domain.external.ExternalPerson

data class PeopleSavedEvent(
    val people: List<Person>,
    val externalPeople: List<ExternalPerson>,
)
