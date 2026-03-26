package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonUnwrapped
import me.fortumanov.streamhog.library.domain.ExternalIdType
import me.fortumanov.streamhog.library.domain.external.ExternalIds

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbPerson(
    val id: Int?,
    val name: String?,
    val gender: Int?,
    @JsonProperty("credit_id")
    val creditId: String?,
    @JsonProperty("profile_path")
    val profilePath: String?,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbPersonCredit(
    @JsonUnwrapped
    val person: TmdbPerson,
    @JsonProperty("original_name")
    val originalName: String?,
    @JsonProperty("known_for_department")
    val knownForDepartment: String?,
    val adult: Boolean?,
    val popularity: Double?,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbCrew(
    @JsonUnwrapped
    val personCredit: TmdbPersonCredit,
    val job: String,
    val department: String?,
) {

    val id: ExternalIds
        get() = mapOf(ExternalIdType.TMDB to personCredit.person.id.toString())

    val name: String?
        get() = personCredit.person.name

    val url: String?
        get() = personCredit.person.profilePath?.let {
            "${TmdbUrls.BASE_IMAGE_URL}$it"
        }
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbCast(
    @JsonUnwrapped
    val personCredit: TmdbPersonCredit,
    val character: String,
    val order: Int,
) {

    val id: ExternalIds
        get() = mapOf(ExternalIdType.TMDB to personCredit.person.id.toString())

    val name: String?
        get() = personCredit.person.name

    val url: String?
        get() = personCredit.person.profilePath?.let {
            "${TmdbUrls.BASE_IMAGE_URL}$it"
        }
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbCredits(
    val cast: List<TmdbCast>,

    val crew: List<TmdbCrew>,

    @JsonProperty("guest_stars")
    val guestStars: List<TmdbCast> = listOf(),
)
